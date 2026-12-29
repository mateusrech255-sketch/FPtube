package br.com.fpagency.fptube.download

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.core.content.ContextCompat
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.*
import br.com.fpagency.fptube.core.AppLogger
import br.com.fpagency.fptube.data.DownloadDao
import br.com.fpagency.fptube.data.DownloadStatus
import br.com.fpagency.fptube.data.SettingsManager
import br.com.fpagency.fptube.engine.DownloadEngine
import br.com.fpagency.fptube.engine.DownloadTransferCoordinator
import br.com.fpagency.fptube.engine.EngineConfigUpdater
import br.com.fpagency.fptube.engine.EngineManager
import br.com.fpagency.fptube.engine.InstagramExtractor
import br.com.fpagency.fptube.engine.KwaiExtractor
import br.com.fpagency.fptube.engine.SegmentedDownloader
import br.com.fpagency.fptube.engine.SnackVideoExtractor
import br.com.fpagency.fptube.engine.TikTokExtractor
import br.com.fpagency.fptube.engine.YoutubeDLConfig
import br.com.fpagency.fptube.engine.YoutubeDLUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@HiltWorker
class DownloadWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val downloadDao: DownloadDao,
    private val settingsManager: SettingsManager,
    private val engine: DownloadEngine,
    private val fileMover: FileMover,
    private val engineManager: EngineManager,
    private val transferCoordinator: DownloadTransferCoordinator,
    private val engineConfigUpdater: EngineConfigUpdater
) : CoroutineWorker(context, workerParams) {

    private val channelId = "FPtube_Downloads"
    private var currentProcessId: String? = null

    companion object {
        private val SPEED_REGEX = Regex("""(\d+\.?\d*\s?[KMGT]i?B/s)""")
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val downloadId = inputData.getLong("DOWNLOAD_ID", -1L)
        val download = downloadDao.getDownloadById(downloadId)
        val title = download?.title ?: context.getString(br.com.fpagency.fptube.core.R.string.notif_default_title)
        val preparing = context.getString(br.com.fpagency.fptube.core.R.string.notif_preparing)
        return createForegroundInfo(downloadId, title, preparing, download?.platform)
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val downloadId = inputData.getLong("DOWNLOAD_ID", -1L)
        if (downloadId == -1L) return@withContext Result.failure()

        val download = downloadDao.getDownloadById(downloadId) ?: return@withContext Result.failure()
        
        val showProgressNotif = settingsManager.showProgressNotification.first()
        val showCompletedNotif = settingsManager.showCompletedNotification.first()
        val progressNotifId = (10000 + download.id).toInt()

        try {
            createNotificationChannel()
            
            // Garantir inicialização do motor no processo do Worker
            if (!engineManager.awaitEngineReady()) {
                throw Exception("Falha ao inicializar o motor de download")
            }

            if (showProgressNotif) {
                val startingText = context.getString(br.com.fpagency.fptube.core.R.string.notif_starting)
                val fgInfo = createForegroundInfo(download.id, download.title, startingText, download.platform)
                try {
                    setForeground(fgInfo)
                } catch (e: Exception) {
                    AppLogger.w("Falha ao entrar em foreground (Android 12+ restriction)", "DownloadWorker", e)
                }
                notifyUser(progressNotifId, fgInfo.notification)
            }
            
            AppLogger.i("Worker: Aguardando slot de transferência para download ${download.id}", "DownloadWorker")
            downloadDao.updateStatus(downloadId, DownloadStatus.QUEUED)
            
            val tempDir = File(context.noBackupFilesDir, "downloads")
            if (!tempDir.exists()) {
                tempDir.mkdirs()
            } else {
                // Limpeza de órfãos de sessões anteriores que falharam/travam
                tempDir.listFiles()?.forEach { file ->
                    if (System.currentTimeMillis() - file.lastModified() > 24 * 60 * 60 * 1000) {
                        file.delete()
                    }
                }
            }

            val speedLimit = settingsManager.speedLimit.first()
            
            val downloadFormat = if (download.formatId != null) {
                if (download.platform == "YOUTUBE") {
                    "${download.formatId}+(bestaudio[ext=m4a]/bestaudio)/best"
                } else {
                    if (download.formatId == "0" || download.formatId == "unknown") "best" else download.formatId!!
                }
            } else {
                if (download.platform == "YOUTUBE") {
                    "bv*+ba/bestvideo+bestaudio/best"
                } else {
                    "best"
                }
            }

            val options = YoutubeDLConfig.getBaseOptions(download.platform).toMutableMap()
            val extraArgs = YoutubeDLConfig.getExtraArgs().toMutableList()
            val resumeKey = "dl_${downloadId}"
            options["resume_key"] = resumeKey

            val maxBytesPerSec = SegmentedDownloader.parseSpeedLimitBytesPerSec(speedLimit)
            if (maxBytesPerSec > 0L) {
                options["max_bytes_per_sec"] = maxBytesPerSec.toString()
            }
            
            val processId = "dl_${downloadId}_${System.currentTimeMillis()}"
            currentProcessId = processId

            var targetUrl = download.url
            var targetFormat = downloadFormat
            var lastResolvedYouTubeClient: String? = null
            val failedYouTubeClients = mutableSetOf<String>()

            val isAudioRequest = download.downloadType.equals("audio", ignoreCase = true) ||
                download.downloadType.equals("Áudio", ignoreCase = true)

            suspend fun resolvePlatformStream(forceRefresh: Boolean) {
                if (download.platform == "KWAI") {
                    val freshMediaUrl = KwaiExtractor.getFreshMediaUrl(download.url, download.formatId, forceRefresh = forceRefresh)
                    if (!freshMediaUrl.isNullOrBlank()) {
                        AppLogger.i("[KWAI] URL de mídia fresca obtida para o download (refresh=$forceRefresh)", "DownloadWorker")
                        targetUrl = freshMediaUrl
                        targetFormat = "best"
                        if (isAudioRequest || download.formatId == "kwai_audio") {
                            options["ext"] = "m4a"
                            options["extract_audio"] = "true"
                        }
                        if (download.resolution?.contains("1080") == true || download.formatId == "kwai_1080p") {
                            options["target_height"] = "1080"
                        } else if (download.resolution?.contains("720") == true || download.formatId == "kwai_720p") {
                            options["target_height"] = "720"
                        }
                    }
                }

                if (download.platform == "INSTAGRAM") {
                    val freshMediaUrl = InstagramExtractor.getFreshMediaUrl(download.url, download.formatId, forceRefresh = forceRefresh)
                    if (!freshMediaUrl.isNullOrBlank()) {
                        AppLogger.i("[INSTAGRAM] URL de mídia fresca obtida para o download (refresh=$forceRefresh)", "DownloadWorker")
                        targetUrl = freshMediaUrl
                        targetFormat = "best"
                        val isImage = download.formatId?.contains("image") == true || freshMediaUrl.contains(".jpg") || freshMediaUrl.contains(".jpeg") || freshMediaUrl.contains(".png") || freshMediaUrl.contains(".webp")
                        if (isImage) {
                            options["ext"] = "jpg"
                        } else if (isAudioRequest || download.formatId == "instagram_audio") {
                            options["ext"] = "m4a"
                            options["extract_audio"] = "true"
                        } else {
                            if (download.resolution?.contains("1080") == true || download.formatId == "instagram_1080p") {
                                options["target_height"] = "1080"
                            } else if (download.resolution?.contains("720") == true || download.formatId == "instagram_720p") {
                                options["target_height"] = "720"
                            }
                        }
                    }
                }

                if (download.platform == "SNACKVIDEO") {
                    val freshMediaUrl = SnackVideoExtractor.getFreshMediaUrl(download.url, download.formatId, forceRefresh = forceRefresh)
                    if (!freshMediaUrl.isNullOrBlank()) {
                        AppLogger.i("[SNACKVIDEO] URL de mídia fresca obtida para o download (refresh=$forceRefresh)", "DownloadWorker")
                        targetUrl = freshMediaUrl
                        targetFormat = "best"
                        if (isAudioRequest || download.formatId == "snack_audio") {
                            options["ext"] = "m4a"
                            options["extract_audio"] = "true"
                        }
                        if (download.resolution?.contains("1080") == true || download.formatId == "snack_1080p") {
                            options["target_height"] = "1080"
                        } else if (download.resolution?.contains("720") == true || download.formatId == "snack_720p") {
                            options["target_height"] = "720"
                        }
                    }
                }

                if (download.platform == "TIKTOK") {
                    val resolvedTikTok = TikTokExtractor.resolveStream(
                        originalUrl = download.url,
                        preferredFormatId = download.formatId,
                        downloadType = download.downloadType,
                        forceRefresh = forceRefresh
                    ) ?: throw Exception("Não foi possível extrair a URL de mídia do TikTok.")

                    AppLogger.i("[TIKTOK] Stream resolvido (format=${resolvedTikTok.formatId}, ext=${resolvedTikTok.ext}, refresh=$forceRefresh)", "DownloadWorker")
                    targetUrl = resolvedTikTok.mediaUrl
                    targetFormat = "best"
                    options["ext"] = resolvedTikTok.ext
                    options["User-Agent"] = resolvedTikTok.userAgent
                    if (download.resolution?.contains("1080") == true || download.formatId == "tiktok_hd_nowm") {
                        options["target_height"] = "1080"
                    } else if (download.resolution?.contains("720") == true || download.formatId == "tiktok_sd_nowm") {
                        options["target_height"] = "720"
                    }
                }

                if (download.platform == "YOUTUBE") {
                    val resolvedStream = YoutubeDLUtils.resolveYouTubeStream(
                        originalUrl = download.url,
                        preferredFormatId = download.formatId,
                        downloadType = download.downloadType,
                        forceRefresh = forceRefresh,
                        excludedClients = if (forceRefresh) failedYouTubeClients.toSet() else emptySet()
                    ) ?: run {
                        val reason = YoutubeDLUtils.getLastYouTubeError(download.url)
                        val msg = if (!reason.isNullOrBlank()) {
                            "Não foi possível extrair a URL de mídia direta do YouTube ($reason)."
                        } else {
                            "Não foi possível extrair a URL de mídia direta do YouTube."
                        }
                        throw Exception(msg)
                    }

                    lastResolvedYouTubeClient = resolvedStream.clientName
                    AppLogger.i("[YOUTUBE] Stream resolvido (client=${resolvedStream.clientName}, format=${resolvedStream.formatId}, ext=${resolvedStream.ext}, refresh=$forceRefresh)", "DownloadWorker")
                    targetUrl = resolvedStream.mediaUrl
                    targetFormat = "best"
                    options["ext"] = resolvedStream.ext
                    options["User-Agent"] = resolvedStream.userAgent
                    if (!resolvedStream.audioUrl.isNullOrBlank()) {
                        options["audio_url"] = resolvedStream.audioUrl!!
                    } else {
                        options.remove("audio_url")
                    }
                }
            }

            resolvePlatformStream(forceRefresh = false)

            var lastUpdate = 0L
            val isEngineFinished = java.util.concurrent.atomic.AtomicBoolean(false)
            var activeProgressJob: kotlinx.coroutines.Job? = null
            val workerScope = this

            val progressCallback: (Float, Long, Long, Long, String) -> Unit = { progress, downloadedBytes, totalBytes, eta, speed ->
                if (progress >= 0f && !isStopped && !isEngineFinished.get()) {
                    val now = System.currentTimeMillis()
                    if ((now - lastUpdate) > 1000 && activeProgressJob?.isActive != true) {
                        lastUpdate = now
                        activeProgressJob = workerScope.launch {
                            if (isStopped || isEngineFinished.get()) return@launch
                            val current = downloadDao.getDownloadById(downloadId)
                            if (current != null && current.status == DownloadStatus.DOWNLOADING && !isEngineFinished.get()) {
                                val cleanSpeed = SPEED_REGEX.find(speed)?.value ?: speed.replace("[download]", "").trim()
                                
                                val formattedEta = formatEta(eta, applicationContext)
                                downloadDao.update(
                                    current.copy(
                                        progress = progress.toInt(),
                                        downloadedSize = if (downloadedBytes > 0L) downloadedBytes else current.downloadedSize,
                                        totalSize = if (totalBytes > 0L) totalBytes else current.totalSize,
                                        speed = cleanSpeed,
                                        eta = formattedEta
                                    )
                                )
                                if (showProgressNotif) {
                                    val statusText = context.getString(
                                        br.com.fpagency.fptube.core.R.string.notif_downloading_status,
                                        cleanSpeed,
                                        formattedEta
                                    )
                                    val fgInfo = createForegroundInfo(current.id, current.title, statusText, current.platform, progress.toInt())
                                    try {
                                        setForeground(fgInfo)
                                    } catch (_: Exception) {
                                        // Silent fail for foreground update
                                    }
                                    notifyUser(progressNotifId, fgInfo.notification)
                                }
                            }
                        }
                    }
                }
            }

            val preferredMaxConns = engineConfigUpdater.currentConfig.segmentedMaxConnections
            val result = transferCoordinator.withTransferSlot(downloadId, preferredMaxConns) { effectiveMaxConns ->
                if (isStopped) {
                    return@withTransferSlot br.com.fpagency.fptube.engine.EngineResult(1, "", "Download cancelled")
                }
                downloadDao.updateStatus(downloadId, DownloadStatus.DOWNLOADING)
                var attemptResult = engine.executeWithStats(
                    url = targetUrl,
                    outputDir = tempDir,
                    format = targetFormat,
                    options = options,
                    extraArgs = extraArgs,
                    processId = processId,
                    maxConnectionsOverride = effectiveMaxConns,
                    onProgressWithStats = progressCallback
                )

                val maxRefreshRetries = if (download.platform == "YOUTUBE") 3 else 1
                var refreshAttempt = 0
                while (attemptResult.exitCode != 0 && !isStopped && refreshAttempt < maxRefreshRetries) {
                    if (attemptResult.error == "INSUFFICIENT_STORAGE") break
                    refreshAttempt++
                    if (download.platform == "YOUTUBE") {
                        lastResolvedYouTubeClient?.let { failedYouTubeClients.add(it) }
                    }
                    AppLogger.w(
                        "Tentativa $refreshAttempt falhou (${attemptResult.error}). Renovando URL sem cache (excluídos=$failedYouTubeClients)...",
                        "DownloadWorker"
                    )
                    try {
                        resolvePlatformStream(forceRefresh = true)
                    } catch (e: Exception) {
                        AppLogger.w("Não foi possível resolver stream alternativo: ${e.message}", "DownloadWorker")
                        break
                    }
                    if (download.platform == "YOUTUBE" && lastResolvedYouTubeClient != null && lastResolvedYouTubeClient in failedYouTubeClients) {
                        AppLogger.w("Todos os clientes YouTube disponíveis já falharam ($failedYouTubeClients).", "DownloadWorker")
                        break
                    }
                    attemptResult = engine.executeWithStats(
                        url = targetUrl,
                        outputDir = tempDir,
                        format = targetFormat,
                        options = options,
                        extraArgs = extraArgs,
                        processId = processId,
                        maxConnectionsOverride = effectiveMaxConns,
                        onProgressWithStats = progressCallback
                    )
                }
                attemptResult
            }

            // Garante que nenhuma coroutine de progresso continue rodando ou sobrescreva o status final
            isEngineFinished.set(true)
            activeProgressJob?.cancel()
            activeProgressJob?.join()

            if (result.exitCode == 0) {
                val downloadedFile = findActualDownloadedFile(tempDir, resumeKey)
                if (downloadedFile != null) {
                    if (!validateFileIntegrity(downloadedFile, download.downloadType)) {
                        throw Exception("Falha de integridade do arquivo. Arquivo incompleto ou corrompido.")
                    }
                    val finalFileBytes = downloadedFile.length()
                    val locationUri = settingsManager.downloadLocationUri.first()
                    val finalPath = fileMover.moveToFinalLocation(downloadedFile, download.title, download.downloadType, locationUri)
                    
                    downloadDao.update(download.copy(
                        status = DownloadStatus.COMPLETED,
                        progress = 100,
                        downloadedSize = finalFileBytes,
                        totalSize = finalFileBytes,
                        filePath = finalPath,
                        speed = null,
                        eta = null,
                        lastError = null,
                        stackTrace = null
                    ))

                    cancelNotification(progressNotifId)
                    if (showCompletedNotif) {
                        showCompletionNotification(download.id, download.title)
                    }
                    
                    cleanupTempFilesForKey(tempDir, resumeKey)
                    
                    return@withContext Result.success()
                } else {
                    throw Exception("Arquivo baixado não encontrado")
                }
            } else {
                throw Exception(result.error)
            }
        } catch (e: Exception) {
            cancelNotification((10000 + download.id).toInt())
            if (isStopped) {
                AppLogger.i("Worker: Download ${download.id} parado (pausado ou cancelado)", "DownloadWorker")
                return@withContext Result.success()
            }
            if (settingsManager.showCompletedNotification.first()) {
                showFailureNotification(download.id, download.title, e.message)
            }
            AppLogger.e("Worker: Erro no download ${download.id}", "DownloadWorker", e)
            downloadDao.updateError(downloadId, DownloadStatus.FAILED, e.message ?: e.toString(), e.stackTraceToString())
            return@withContext Result.failure()
        } finally {
            withContext(NonCancellable) {
                val pid = currentProcessId
                pid?.let { engine.cancel(it) }
                
                // Preserve .part/.seg on PAUSED and transient FAILED states so HTTP Range resume works.
                // Clean up immediately only on explicit CANCELLED state.
                val current = downloadDao.getDownloadById(downloadId)
                if (current?.status == DownloadStatus.CANCELLED) {
                    try {
                        val tempDir = File(context.noBackupFilesDir, "downloads")
                        cleanupTempFilesForKey(tempDir, "dl_${downloadId}")
                    } catch (_: Exception) { /* silent */ }
                }
                currentProcessId = null
            }
        }
    }

    private fun cleanupTempFilesForKey(dir: File, resumeKey: String) {
        runCatching {
            dir.listFiles { _, name ->
                name.startsWith("media_${resumeKey}.") ||
                    name.startsWith("temp_v_${resumeKey}.") ||
                    name.startsWith("temp_a_${resumeKey}.") ||
                    name.startsWith("temp_up_${resumeKey}.") ||
                    name.startsWith("temp_audio_${resumeKey}.")
            }?.forEach { it.delete() }
        }
    }

    private fun findActualDownloadedFile(dir: File, resumeKey: String): File? {
        return dir.listFiles()
            ?.asSequence()
            ?.filter {
                it.name.startsWith("media_${resumeKey}.") &&
                !it.name.endsWith(".part") &&
                !it.name.endsWith(".seg") &&
                !it.name.endsWith(".temp") &&
                !it.name.endsWith(".ytdl") &&
                !it.name.endsWith(".aria2")
            }
            ?.maxByOrNull { it.lastModified() }
    }

    private fun validateFileIntegrity(file: File, downloadType: String?): Boolean {
        if (!file.exists() || file.length() == 0L) return false
        
        if (!file.name.endsWith(".mp4", true) &&
            !file.name.endsWith(".m4a", true) &&
            !file.name.endsWith(".mp3", true) &&
            !file.name.endsWith(".webm", true)
        ) {
            return true
        }

        val isAudioExpected = downloadType.equals("audio", ignoreCase = true) ||
            downloadType.equals("Áudio", ignoreCase = true)
        val isVideoExpected = downloadType.equals("video", ignoreCase = true) ||
            downloadType.equals("Vídeo", ignoreCase = true)

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) != null
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) != null
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val duration = durationStr?.toLongOrNull() ?: 0L

            if (duration > 0L && (hasVideo || hasAudio)) {
                if (isAudioExpected && !hasAudio) return false
                if (isVideoExpected && !hasVideo) return false
                return true
            }
        } catch (e: Exception) {
            AppLogger.w("MediaMetadataRetriever falhou, tentando MediaExtractor: ${e.message}", "DownloadWorker")
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }

        // Fallback via MediaExtractor (para containers WebM/AV1/Opus válidos)
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            var hasVideoTrack = false
            var hasAudioTrack = false
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("video/")) hasVideoTrack = true
                if (mime.startsWith("audio/")) hasAudioTrack = true
            }
            if (!hasVideoTrack && !hasAudioTrack) return false
            if (isAudioExpected && !hasAudioTrack) return false
            if (isVideoExpected && !hasVideoTrack) return false
            return true
        } catch (e: Exception) {
            AppLogger.e("Falha na integridade MediaExtractor", "DownloadWorker", e)
            return false
        } finally {
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    private val channelProgressId = "FPtube_Downloads"
    private val channelCompletedId = "FPtube_Completed"

    private fun createNotificationChannel() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        
        val progressChannel = NotificationChannel(
            channelProgressId,
            context.getString(br.com.fpagency.fptube.core.R.string.notif_channel_progress_name),
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(progressChannel)

        val completedChannel = NotificationChannel(
            channelCompletedId,
            context.getString(br.com.fpagency.fptube.core.R.string.notif_channel_completed_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(completedChannel)
    }

    private fun notifyUser(notificationId: Int, notification: Notification) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                manager.notify(notificationId, notification)
            }
        } else {
            manager.notify(notificationId, notification)
        }
    }

    private fun cancelNotification(notificationId: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.cancel(notificationId)
    }

    private fun createProgressNotification(
        downloadId: Long,
        title: String,
        content: String,
        platform: String? = null,
        progress: Int = -1
    ): Notification {
        val notificationTitle = if (!platform.isNullOrEmpty()) {
            context.getString(br.com.fpagency.fptube.core.R.string.notif_downloading_title, platform)
        } else {
            title
        }

        val builder = NotificationCompat.Builder(context, channelProgressId)
            .setContentTitle(notificationTitle)
            .setContentText(content)
            .setSubText(if (!platform.isNullOrEmpty()) title else null)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setOnlyAlertOnce(true)

        if (progress in 0..100) {
            builder.setProgress(100, progress, false)
        } else {
            builder.setProgress(100, 0, true)
        }

        return builder.build()
    }

    private fun createForegroundInfo(
        downloadId: Long,
        title: String,
        content: String,
        platform: String? = null,
        progress: Int = -1
    ): ForegroundInfo {
        val notifId = (10000 + downloadId).toInt()
        val notification = createProgressNotification(downloadId, title, content, platform, progress)
        
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notifId, notification)
        }
    }

    private fun showCompletionNotification(downloadId: Long, title: String) {
        val notifId = (20000 + downloadId).toInt()
        
        val intent = Intent().setClassName(context.packageName, "br.com.fpagency.fptube.MainActivity").apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("INITIAL_ROUTE", "downloads")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelCompletedId)
            .setContentTitle(context.getString(br.com.fpagency.fptube.core.R.string.notif_completed_title))
            .setContentText(title)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notifyUser(notifId, notification)
    }

    private fun showFailureNotification(downloadId: Long, title: String, errorMsg: String?) {
        val notifId = (30000 + downloadId).toInt()
        
        val intent = Intent().setClassName(context.packageName, "br.com.fpagency.fptube.MainActivity").apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("INITIAL_ROUTE", "downloads")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelCompletedId)
            .setContentTitle(context.getString(br.com.fpagency.fptube.core.R.string.notif_failed_title))
            .setContentText(title)
            .setSubText(errorMsg)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notifyUser(notifId, notification)
    }

    private fun formatEta(etaSeconds: Long, context: Context): String {
        if (etaSeconds <= 0) return context.getString(br.com.fpagency.fptube.core.R.string.eta_remaining, "0s")
        val hours = etaSeconds / 3600
        val minutes = (etaSeconds % 3600) / 60
        val seconds = etaSeconds % 60
        
        val timeStr = buildString {
            if (hours > 0) {
                append("${hours}h ")
            }
            if (minutes > 0 || hours > 0) {
                append("${minutes}m ")
            }
            append("${seconds}s")
        }.trim()
        
        return context.getString(br.com.fpagency.fptube.core.R.string.eta_remaining, timeStr)
    }
}
