package br.com.fpagency.fptube.engine

import br.com.fpagency.fptube.core.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mecanismo nativo em Kotlin puro de download HTTP(S) segmentado multi-conexão (estilo Aria2).
 *
 * Recursos:
 * - Sondagem automática de suporte a HTTP Range (`206 Partial Content` / `Accept-Ranges: bytes`) e `clen=` (googlevideo).
 * - Divisão adaptativa em segmentos com concorrência controlada por `Semaphore`.
 * - Persistência de progresso por segmento em arquivo `.seg` para retomada segura após pausa/reinício.
 * - Controle de banda (rate limiting) em bytes/segundo.
 * - Retry com backoff exponencial por segmento e limpeza automática de arquivos de controle.
 */
@Singleton
class SegmentedDownloader @Inject constructor() {

    enum class RangeMode {
        NONE,
        HTTP_HEADER,
        GOOGLE_QUERY_PARAM
    }

    data class SegmentPlan(
        val totalBytes: Long,
        val chunkSize: Long,
        val totalChunks: Int,
        val workerCount: Int
    )

    companion object {
        private const val BUFFER_SIZE = 64 * 1024
        private const val PROGRESS_THROTTLE_MS = 250L
        private const val MIN_CHUNK_SIZE = 1024L * 1024L // 1 MB mínimo por segmento
        private const val MAX_RETRIES_PER_CHUNK = 3
        private val CONTENT_RANGE_REGEX = Regex("""bytes\s+\d+-\d+/(\d+)""", RegexOption.IGNORE_CASE)

        fun buildSegmentPlan(
            totalBytes: Long,
            minSizeBytes: Long,
            preferredChunkSize: Long,
            maxConnections: Int
        ): SegmentPlan? {
            if (totalBytes < minSizeBytes || totalBytes <= 0L || maxConnections <= 1) return null
            // Adapta o tamanho do chunk para arquivos médios (ex.: 4-24 MB) aproveitarem múltiplas conexões
            val adaptiveChunk = minOf(
                preferredChunkSize,
                maxOf(MIN_CHUNK_SIZE, totalBytes / maxConnections.coerceAtLeast(1))
            )
            val totalChunks = ((totalBytes + adaptiveChunk - 1L) / adaptiveChunk).toInt()
            if (totalChunks <= 1) return null
            val workerCount = minOf(maxConnections, totalChunks).coerceIn(1, 8)
            return SegmentPlan(
                totalBytes = totalBytes,
                chunkSize = adaptiveChunk,
                totalChunks = totalChunks,
                workerCount = workerCount
            )
        }

        fun parseContentRangeTotal(contentRange: String?): Long? {
            if (contentRange.isNullOrBlank()) return null
            val match = CONTENT_RANGE_REGEX.find(contentRange.trim()) ?: return null
            return match.groupValues[1].toLongOrNull()?.takeIf { it > 0L }
        }

        fun parseSpeedLimitBytesPerSec(limitSetting: String?): Long {
            if (limitSetting.isNullOrBlank() || limitSetting.equals("Ilimitado", ignoreCase = true)) {
                return 0L
            }
            val clean = limitSetting.trim().lowercase(Locale.US)
            val number = Regex("""(\d+(?:\.\d+)?)""").find(clean)?.groupValues?.get(1)?.toDoubleOrNull()
                ?: return 0L
            val bitsPerSec = when {
                clean.contains("mbps") || clean.endsWith("m") -> number * 1_000_000.0
                clean.contains("kbps") || clean.endsWith("k") -> number * 1_000.0
                else -> number * 1_000.0
            }
            return (bitsPerSec / 8.0).toLong().coerceAtLeast(1024L)
        }

        internal fun stripRangeParam(url: String): String {
            var cleaned = url.replace(Regex("""([?&])range=[^&]*&"""), "$1")
            cleaned = cleaned.replace(Regex("""[?&]range=[^&]*$"""), "")
            return cleaned
        }
    }

    suspend fun download(
        streamUrl: String,
        targetFile: File,
        userAgent: String,
        rules: EngineRulesConfig,
        maxBytesPerSec: Long = 0L,
        maxConnectionsOverride: Int? = null,
        globalBandwidthController: BandwidthController? = null,
        isCancelled: () -> Boolean,
        onProgress: (Float, Long, String) -> Unit
    ): Pair<Boolean, String> = downloadWithStats(
        streamUrl = streamUrl,
        targetFile = targetFile,
        userAgent = userAgent,
        rules = rules,
        maxBytesPerSec = maxBytesPerSec,
        maxConnectionsOverride = maxConnectionsOverride,
        globalBandwidthController = globalBandwidthController,
        isCancelled = isCancelled,
        onProgressWithStats = { progress, _, _, eta, speed -> onProgress(progress, eta, speed) }
    )

    suspend fun downloadWithStats(
        streamUrl: String,
        targetFile: File,
        userAgent: String,
        rules: EngineRulesConfig,
        maxBytesPerSec: Long = 0L,
        maxConnectionsOverride: Int? = null,
        globalBandwidthController: BandwidthController? = null,
        isCancelled: () -> Boolean,
        onProgressWithStats: (progress: Float, downloadedBytes: Long, totalBytes: Long, etaSeconds: Long, speedStr: String) -> Unit
    ): Pair<Boolean, String> = coroutineScope {
        val segFile = File(targetFile.parentFile, "${targetFile.name}.seg")
        val localRateLimiter = if (globalBandwidthController == null && maxBytesPerSec > 0L) {
            BandwidthLimiter(maxBytesPerSec)
        } else null
        val effectiveMaxConnections = (maxConnectionsOverride ?: rules.segmentedMaxConnections)
            .coerceIn(1, rules.segmentedMaxConnections.coerceAtLeast(1))

        val clenBytes = DownloadEngine.CLEN_REGEX.find(streamUrl)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val isGoogleVideo = streamUrl.contains("googlevideo.com", ignoreCase = true)

        if (isGoogleVideo && clenBytes > 0L) {
            if (!hasEnoughDiskSpace(targetFile, clenBytes)) {
                return@coroutineScope Pair(false, "INSUFFICIENT_STORAGE")
            }
            val plan = buildSegmentPlan(
                totalBytes = clenBytes,
                minSizeBytes = rules.segmentedMinSizeBytes,
                preferredChunkSize = rules.segmentedChunkSizeBytes,
                maxConnections = effectiveMaxConnections
            )
            if (plan != null) {
                val tailCheck = probeGoogleVideoTail(
                    baseGoogleUrl = stripRangeParam(streamUrl),
                    totalBytes = clenBytes,
                    userAgent = userAgent
                )
                if (!tailCheck.first) {
                    return@coroutineScope tailCheck
                }

                return@coroutineScope downloadSegmented(
                    streamUrl = streamUrl,
                    targetFile = targetFile,
                    segFile = segFile,
                    plan = plan,
                    rangeMode = RangeMode.GOOGLE_QUERY_PARAM,
                    userAgent = userAgent,
                    rateLimiter = localRateLimiter,
                    globalBandwidthController = globalBandwidthController,
                    isCancelled = isCancelled,
                    onProgressWithStats = onProgressWithStats
                )
            }
        }

        // Sondagem universal para servidores HTTP(S) com Range: bytes=0-0
        var probeConn: HttpURLConnection? = null
        try {
            val opened = NetworkSecurityUtils.openSafeConnectionWithRedirects(
                startUrl = streamUrl,
                connectTimeoutMs = 15000,
                readTimeoutMs = 30000,
                headers = mapOf(
                    "User-Agent" to userAgent,
                    "Range" to "bytes=0-0"
                )
            ) ?: return@coroutineScope Pair(false, "URL bloqueada ou falha ao conectar")
            probeConn = opened.second

            val code = probeConn.responseCode
            val contentType = probeConn.contentType?.lowercase(Locale.US) ?: ""
            if (contentType.contains("text/html")) {
                return@coroutineScope Pair(false, "Servidor retornou página HTML em vez de mídia ($contentType)")
            }

            if (code == HttpURLConnection.HTTP_PARTIAL) { // 206 Partial Content
                val totalBytes = parseContentRangeTotal(probeConn.getHeaderField("Content-Range")) ?: 0L
                val resolvedUrl = opened.first
                probeConn.disconnect()
                probeConn = null

                if (totalBytes > 0L && !hasEnoughDiskSpace(targetFile, totalBytes)) {
                    return@coroutineScope Pair(false, "INSUFFICIENT_STORAGE")
                }

                val plan = buildSegmentPlan(
                    totalBytes = totalBytes,
                    minSizeBytes = rules.segmentedMinSizeBytes,
                    preferredChunkSize = rules.segmentedChunkSizeBytes,
                    maxConnections = effectiveMaxConnections
                )
                if (plan != null) {
                    return@coroutineScope downloadSegmented(
                        streamUrl = resolvedUrl,
                        targetFile = targetFile,
                        segFile = segFile,
                        plan = plan,
                        rangeMode = RangeMode.HTTP_HEADER,
                        userAgent = userAgent,
                        rateLimiter = localRateLimiter,
                        globalBandwidthController = globalBandwidthController,
                        isCancelled = isCancelled,
                        onProgressWithStats = onProgressWithStats
                    )
                }
                return@coroutineScope downloadSingleStream(
                    streamUrl = resolvedUrl,
                    existingConn = null,
                    targetFile = targetFile,
                    segFile = segFile,
                    userAgent = userAgent,
                    rateLimiter = localRateLimiter,
                    globalBandwidthController = globalBandwidthController,
                    isCancelled = isCancelled,
                    onProgressWithStats = onProgressWithStats
                )
            }

            if (code in 200..299) {
                val result = downloadSingleStream(
                    streamUrl = opened.first,
                    existingConn = probeConn,
                    targetFile = targetFile,
                    segFile = segFile,
                    userAgent = userAgent,
                    rateLimiter = localRateLimiter,
                    globalBandwidthController = globalBandwidthController,
                    isCancelled = isCancelled,
                    onProgressWithStats = onProgressWithStats
                )
                probeConn = null
                return@coroutineScope result
            }

            // Alguns servidores retornam 416 ou 403 em Range: bytes=0-0; tenta GET simples sem Range
            probeConn.disconnect()
            probeConn = null
            return@coroutineScope downloadSingleStream(
                streamUrl = streamUrl,
                existingConn = null,
                targetFile = targetFile,
                segFile = segFile,
                userAgent = userAgent,
                rateLimiter = localRateLimiter,
                globalBandwidthController = globalBandwidthController,
                isCancelled = isCancelled,
                onProgressWithStats = onProgressWithStats
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@coroutineScope Pair(false, e.message ?: "Erro de conexão durante o download")
        } finally {
            probeConn?.disconnect()
        }
    }

    private fun hasEnoughDiskSpace(targetFile: File, requiredBytes: Long): Boolean {
        return runCatching {
            val dir = targetFile.parentFile ?: return true
            if (!dir.exists()) dir.mkdirs()
            val stat = android.os.StatFs(dir.absolutePath)
            val safetyMargin = 16L * 1024L * 1024L
            stat.availableBytes >= (requiredBytes + safetyMargin)
        }.getOrDefault(true)
    }

    private fun probeGoogleVideoTail(
        baseGoogleUrl: String,
        totalBytes: Long,
        userAgent: String
    ): Pair<Boolean, String> {
        if (totalBytes <= 1024L) return Pair(true, "")
        val tailStart = (totalBytes - 1024L).coerceAtLeast(0L)
        val tailEnd = totalBytes - 1L
        val sep = if (baseGoogleUrl.contains("?")) "&" else "?"
        val tailUrl = "${baseGoogleUrl}${sep}range=$tailStart-$tailEnd"
        var conn: HttpURLConnection? = null
        return try {
            val opened = NetworkSecurityUtils.openSafeConnectionWithRedirects(
                startUrl = tailUrl,
                connectTimeoutMs = 8000,
                readTimeoutMs = 10000,
                headers = mapOf("User-Agent" to userAgent)
            ) ?: return Pair(true, "")
            conn = opened.second
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_FORBIDDEN || code == HttpURLConnection.HTTP_GONE) {
                AppLogger.w("Pré-verificação do segmento final retornou HTTP $code (URL restrita/expirada)", "SegmentedDownloader")
                Pair(false, "HTTP $code no segmento final")
            } else {
                Pair(true, "")
            }
        } catch (_: Exception) {
            // Erros transitórios de rede não bloqueiam o início do download segmentado
            Pair(true, "")
        } finally {
            conn?.disconnect()
        }
    }

    private suspend fun downloadSegmented(
        streamUrl: String,
        targetFile: File,
        segFile: File,
        plan: SegmentPlan,
        rangeMode: RangeMode,
        userAgent: String,
        rateLimiter: BandwidthLimiter?,
        globalBandwidthController: BandwidthController?,
        isCancelled: () -> Boolean,
        onProgressWithStats: (Float, Long, Long, Long, String) -> Unit
    ): Pair<Boolean, String> = coroutineScope {
        val urlFingerprint = urlFingerprint(streamUrl)
        val completedChunks = loadOrInitSegmentState(targetFile, segFile, urlFingerprint, plan)
        val stateLock = Any()

        try {
            val preCompletedBytes = (0 until plan.totalChunks)
                .filter { completedChunks[it] }
                .sumOf { idx ->
                    val start = idx.toLong() * plan.chunkSize
                    val end = minOf(start + plan.chunkSize - 1L, plan.totalBytes - 1L)
                    end - start + 1L
                }

            val totalDownloaded = AtomicLong(preCompletedBytes)
            val lastProgressTime = AtomicLong(0L)
            val fatalError = AtomicReference<String?>(null)
            val startTime = System.currentTimeMillis()
            val semaphore = Semaphore(plan.workerCount)
            val baseGoogleUrl = if (rangeMode == RangeMode.GOOGLE_QUERY_PARAM) {
                stripRangeParam(streamUrl)
            } else {
                streamUrl
            }

            val pendingIndices = (0 until plan.totalChunks).filter { !completedChunks[it] }
            if (pendingIndices.isEmpty() && targetFile.length() == plan.totalBytes) {
                segFile.delete()
                onProgressWithStats(100f, plan.totalBytes, plan.totalBytes, 0L, formatSpeed(0.0))
                return@coroutineScope Pair(true, "")
            }

            val tasks = pendingIndices.map { chunkIdx ->
                async(Dispatchers.IO) {
                    fatalError.get()?.let { return@async Pair(false, it) }
                    semaphore.withPermit {
                        if (!currentCoroutineContext().isActive || isCancelled()) {
                            return@withPermit Pair(false, "Download cancelled")
                        }
                        fatalError.get()?.let { return@withPermit Pair(false, it) }

                        val rangeStart = chunkIdx.toLong() * plan.chunkSize
                        val rangeEnd = minOf(rangeStart + plan.chunkSize - 1L, plan.totalBytes - 1L)
                        val expectedChunkLen = rangeEnd - rangeStart + 1L

                        var chunkSuccess = false
                        var lastErr = ""
                        val buf = ByteArray(BUFFER_SIZE)

                        for (attempt in 0 until MAX_RETRIES_PER_CHUNK) {
                            if (!currentCoroutineContext().isActive || isCancelled()) {
                                return@withPermit Pair(false, "Download cancelled")
                            }
                            fatalError.get()?.let { return@withPermit Pair(false, it) }

                            var writtenInAttempt = 0L
                            var conn: HttpURLConnection? = null
                            try {
                                val (requestUrl, headers) = when (rangeMode) {
                                    RangeMode.GOOGLE_QUERY_PARAM -> {
                                        val sep = if (baseGoogleUrl.contains("?")) "&" else "?"
                                        "${baseGoogleUrl}${sep}range=$rangeStart-$rangeEnd" to mapOf("User-Agent" to userAgent)
                                    }
                                    RangeMode.HTTP_HEADER -> {
                                        streamUrl to mapOf(
                                            "User-Agent" to userAgent,
                                            "Range" to "bytes=$rangeStart-$rangeEnd"
                                        )
                                    }
                                    RangeMode.NONE -> return@withPermit Pair(false, "RangeMode inválido")
                                }

                                val opened = NetworkSecurityUtils.openSafeConnectionWithRedirects(
                                    startUrl = requestUrl,
                                    connectTimeoutMs = 10000,
                                    readTimeoutMs = 25000,
                                    headers = headers
                                )
                                if (opened == null) {
                                    lastErr = "Falha de conexão segura no segmento $chunkIdx"
                                    delay(400L * (attempt + 1))
                                    continue
                                }
                                conn = opened.second

                                val code = conn.responseCode
                                val expectedOk = if (rangeMode == RangeMode.HTTP_HEADER) {
                                    code == HttpURLConnection.HTTP_PARTIAL
                                } else {
                                    code in 200..299
                                }
                                if (!expectedOk) {
                                    lastErr = "HTTP $code no segmento $chunkIdx"
                                    // Fail-fast em HTTP 403/410: após 1 retentativa rápida, aborta todos os demais
                                    // segmentos pendentes para permitir rotação imediata de cliente/URL no Worker.
                                    if ((code == HttpURLConnection.HTTP_FORBIDDEN || code == HttpURLConnection.HTTP_GONE) && attempt >= 1) {
                                        fatalError.compareAndSet(null, lastErr)
                                        return@withPermit Pair(false, lastErr)
                                    }
                                    delay(300L * (attempt + 1))
                                    continue
                                }

                                val cType = conn.contentType?.lowercase(Locale.US) ?: ""
                                if (cType.contains("text/html")) {
                                    val htmlErr = "Recebido HTML em vez de mídia no segmento $chunkIdx"
                                    fatalError.compareAndSet(null, htmlErr)
                                    return@withPermit Pair(false, htmlErr)
                                }

                                val contentLen = conn.contentLengthLong
                                if (contentLen > expectedChunkLen) {
                                    val rangeErr = "Servidor ignorou faixa Range ($contentLen > $expectedChunkLen)"
                                    fatalError.compareAndSet(null, rangeErr)
                                    return@withPermit Pair(false, rangeErr)
                                }

                                RandomAccessFile(targetFile, "rw").use { raf ->
                                    raf.seek(rangeStart)
                                    conn.inputStream.use { input ->
                                        var r: Int
                                        while (input.read(buf).also { r = it } != -1) {
                                            if (!currentCoroutineContext().isActive || isCancelled()) {
                                                return@withPermit Pair(false, "Download cancelled")
                                            }
                                            fatalError.get()?.let { return@withPermit Pair(false, it) }
                                            if (writtenInAttempt + r > expectedChunkLen) {
                                                val overflowErr = "Overflow detectado no segmento $chunkIdx"
                                                fatalError.compareAndSet(null, overflowErr)
                                                return@withPermit Pair(false, overflowErr)
                                            }
                                            if (globalBandwidthController != null) {
                                                globalBandwidthController.acquire(r)
                                            } else {
                                                rateLimiter?.acquire(r)
                                            }
                                            raf.write(buf, 0, r)
                                            writtenInAttempt += r
                                            val downloadedNow = totalDownloaded.addAndGet(r.toLong())

                                            val now = System.currentTimeMillis()
                                            val prevEmit = lastProgressTime.get()
                                            if (now - prevEmit >= PROGRESS_THROTTLE_MS && lastProgressTime.compareAndSet(prevEmit, now)) {
                                                val progress = ((downloadedNow * 100f) / plan.totalBytes).coerceIn(0f, 100f)
                                                val elapsedSec = ((now - startTime) / 1000.0).coerceAtLeast(0.05)
                                                val sessionBytes = (downloadedNow - preCompletedBytes).coerceAtLeast(0L)
                                                val speed = sessionBytes / elapsedSec
                                                val speedStr = formatSpeed(speed)
                                                val eta = if (speed > 0.0) {
                                                    ((plan.totalBytes - downloadedNow) / speed).toLong().coerceAtLeast(0L)
                                                } else 0L
                                                onProgressWithStats(progress, downloadedNow, plan.totalBytes, eta, speedStr)
                                            }
                                        }
                                    }
                                }

                                if (writtenInAttempt == expectedChunkLen) {
                                    synchronized(stateLock) {
                                        completedChunks[chunkIdx] = true
                                        persistSegmentState(segFile, urlFingerprint, plan, completedChunks)
                                    }
                                    chunkSuccess = true
                                    break
                                } else {
                                    totalDownloaded.addAndGet(-writtenInAttempt)
                                    lastErr = "Segmento $chunkIdx incompleto ($writtenInAttempt/$expectedChunkLen)"
                                    delay(400L * (attempt + 1))
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                if (writtenInAttempt > 0) {
                                    totalDownloaded.addAndGet(-writtenInAttempt)
                                }
                                lastErr = e.message ?: "Erro de rede no segmento $chunkIdx"
                                delay(400L * (attempt + 1))
                            } finally {
                                conn?.disconnect()
                            }
                        }

                        if (!chunkSuccess) {
                            Pair(false, lastErr)
                        } else {
                            Pair(true, "")
                        }
                    }
                }
            }

            val results = tasks.awaitAll()
            val failure = fatalError.get()?.let { Pair(false, it) } ?: results.firstOrNull { !it.first }
            if (failure != null) {
                return@coroutineScope failure
            }

            if (targetFile.length() != plan.totalBytes) {
                return@coroutineScope Pair(false, "Tamanho final divergente (${targetFile.length()} vs ${plan.totalBytes})")
            }

            segFile.delete()
            Pair(true, "")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.e("Falha no download segmentado", "SegmentedDownloader", e)
            Pair(false, e.message ?: "Falha no download segmentado")
        }
    }

    private suspend fun downloadSingleStream(
        streamUrl: String,
        existingConn: HttpURLConnection?,
        targetFile: File,
        segFile: File,
        userAgent: String,
        rateLimiter: BandwidthLimiter?,
        globalBandwidthController: BandwidthController?,
        isCancelled: () -> Boolean,
        onProgressWithStats: (Float, Long, Long, Long, String) -> Unit
    ): Pair<Boolean, String> = coroutineScope {
        segFile.delete()
        var connection = existingConn
        try {
            if (connection == null) {
                val opened = NetworkSecurityUtils.openSafeConnectionWithRedirects(
                    startUrl = streamUrl,
                    connectTimeoutMs = 15000,
                    readTimeoutMs = 30000,
                    headers = mapOf("User-Agent" to userAgent)
                ) ?: return@coroutineScope Pair(false, "URL bloqueada ou falha ao conectar")
                connection = opened.second
            }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return@coroutineScope Pair(false, "HTTP error code: $responseCode")
            }

            val contentType = connection.contentType?.lowercase(Locale.US) ?: ""
            if (contentType.contains("text/html")) {
                return@coroutineScope Pair(false, "Servidor retornou página HTML em vez de mídia ($contentType)")
            }

            val fileLength = connection.contentLengthLong
            val startTime = System.currentTimeMillis()
            var lastProgressEmit = 0L
            var bytesDownloaded = 0L

            connection.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        if (!coroutineContext.isActive || isCancelled()) {
                            return@coroutineScope Pair(false, "Download cancelled")
                        }
                        if (globalBandwidthController != null) {
                            globalBandwidthController.acquire(bytesRead)
                        } else {
                            rateLimiter?.acquire(bytesRead)
                        }
                        output.write(buffer, 0, bytesRead)
                        bytesDownloaded += bytesRead

                        val now = System.currentTimeMillis()
                        if (now - lastProgressEmit >= PROGRESS_THROTTLE_MS || (fileLength > 0 && bytesDownloaded == fileLength)) {
                            lastProgressEmit = now
                            val progress = if (fileLength > 0) (bytesDownloaded * 100f) / fileLength else 0f
                            val elapsedSec = ((now - startTime) / 1000.0).coerceAtLeast(0.05)
                            val speed = bytesDownloaded / elapsedSec
                            val speedStr = formatSpeed(speed)
                            val eta = if (speed > 0 && fileLength > 0) ((fileLength - bytesDownloaded) / speed).toLong() else 0L
                            onProgressWithStats(progress, bytesDownloaded, fileLength.coerceAtLeast(0L), eta, speedStr)
                        }
                    }
                    output.flush()
                }
            }

            if (fileLength > 0 && bytesDownloaded < fileLength) {
                return@coroutineScope Pair(false, "Download incompleto ($bytesDownloaded de $fileLength bytes)")
            }
            Pair(true, "")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Pair(false, e.message ?: "Erro de conexão durante o download")
        } finally {
            connection?.disconnect()
        }
    }

    private fun loadOrInitSegmentState(
        targetFile: File,
        segFile: File,
        urlFingerprint: String,
        plan: SegmentPlan
    ): BooleanArray {
        val completed = BooleanArray(plan.totalChunks)
        if (targetFile.exists() && targetFile.length() == plan.totalBytes && segFile.exists()) {
            try {
                val json = JSONObject(segFile.readText(Charsets.UTF_8))
                if (json.optLong("totalBytes") == plan.totalBytes &&
                    json.optLong("chunkSize") == plan.chunkSize &&
                    json.optInt("totalChunks") == plan.totalChunks
                ) {
                    val arr = json.optJSONArray("completed")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val idx = arr.optInt(i, -1)
                            if (idx in 0 until plan.totalChunks) {
                                completed[idx] = true
                            }
                        }
                        return completed
                    }
                }
            } catch (_: Exception) {
                // Estado corrompido: reinicia arquivo de forma limpa
            }
        }

        RandomAccessFile(targetFile, "rw").use { raf ->
            raf.setLength(plan.totalBytes)
        }
        persistSegmentState(segFile, urlFingerprint, plan, completed)
        return completed
    }

    private fun persistSegmentState(
        segFile: File,
        urlFingerprint: String,
        plan: SegmentPlan,
        completed: BooleanArray
    ) {
        runCatching {
            val doneIndices = JSONArray()
            completed.forEachIndexed { index, isDone ->
                if (isDone) doneIndices.put(index)
            }
            val json = JSONObject().apply {
                put("fingerprint", urlFingerprint)
                put("totalBytes", plan.totalBytes)
                put("chunkSize", plan.chunkSize)
                put("totalChunks", plan.totalChunks)
                put("completed", doneIndices)
            }
            segFile.writeText(json.toString(), Charsets.UTF_8)
        }
    }

    private fun urlFingerprint(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun formatSpeed(bytesPerSec: Double): String {
        val kb = bytesPerSec / 1024.0
        return if (kb >= 1024.0) {
            String.format(Locale.US, "%.1f MB/s", kb / 1024.0)
        } else {
            String.format(Locale.US, "%.1f KB/s", kb)
        }
    }

    /**
     * Limitador de largura de banda compartilhado entre as conexões do mesmo download.
     */
    private class BandwidthLimiter(private val bytesPerSec: Long) {
        private val lock = Any()
        private var windowStartMs = System.currentTimeMillis()
        private var bytesInWindow = 0L

        suspend fun acquire(bytes: Int) {
            if (bytesPerSec <= 0L || bytes <= 0) return
            var waitMs = 0L
            synchronized(lock) {
                val now = System.currentTimeMillis()
                val elapsed = now - windowStartMs
                if (elapsed >= 1000L) {
                    windowStartMs = now
                    bytesInWindow = 0L
                }
                bytesInWindow += bytes
                if (bytesInWindow > bytesPerSec) {
                    val expectedMs = (bytesInWindow * 1000L) / bytesPerSec
                    waitMs = (expectedMs - elapsed).coerceIn(10L, 1000L)
                }
            }
            if (waitMs > 0L) {
                delay(waitMs)
            }
        }
    }
}
