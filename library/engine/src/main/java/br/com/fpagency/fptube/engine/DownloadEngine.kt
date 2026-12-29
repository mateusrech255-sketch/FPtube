package br.com.fpagency.fptube.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import br.com.fpagency.fptube.core.AppLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

data class EngineResult(
    val exitCode: Int,
    val output: String,
    val error: String
)

@Singleton
class DownloadEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val segmentedDownloader: SegmentedDownloader,
    private val engineConfigUpdater: EngineConfigUpdater,
    private val globalBandwidthController: BandwidthController
) {
    private val activeProcesses = Collections.synchronizedSet(mutableSetOf<String>())

    companion object {
        internal val CLEN_REGEX = Regex("""[?&]clen=(\d+)""")
        internal val RANGE_PARAM_REGEX = Regex("""([?&])range=[^&]+""")
    }

    suspend fun execute(
        url: String,
        outputDir: File,
        format: String,
        options: Map<String, String> = emptyMap(),
        extraArgs: List<Pair<String, String>> = emptyList(),
        processId: String? = null,
        onProgress: (Float, Long, String) -> Unit
    ): EngineResult = executeWithStats(
        url = url,
        outputDir = outputDir,
        format = format,
        options = options,
        extraArgs = extraArgs,
        processId = processId,
        onProgressWithStats = { progress, _, _, eta, speed -> onProgress(progress, eta, speed) }
    )

    suspend fun executeWithStats(
        url: String,
        outputDir: File,
        format: String,
        options: Map<String, String> = emptyMap(),
        extraArgs: List<Pair<String, String>> = emptyList(),
        processId: String? = null,
        maxConnectionsOverride: Int? = null,
        onProgressWithStats: (progress: Float, downloadedBytes: Long, totalBytes: Long, etaSeconds: Long, speedStr: String) -> Unit
    ): EngineResult = withContext(Dispatchers.IO) {
        if (processId != null) {
            activeProcesses.add(processId)
        }
        try {
            if (!outputDir.exists()) {
                outputDir.mkdirs()
            }

            val rules = engineConfigUpdater.currentConfig
            val ext = options["ext"]?.takeIf { it.isNotBlank() } ?: "mp4"
            val userAgent = options["User-Agent"]?.takeIf { it.isNotBlank() }
                ?: rules.visionOsUserAgent
            val audioUrl = options["audio_url"]?.takeIf { it.isNotBlank() }
            val maxBytesPerSec = options["max_bytes_per_sec"]?.toLongOrNull() ?: 0L
            val useGlobalLimiter = globalBandwidthController.getGlobalLimitBytesPerSec() > 0L

            val baseId = options["resume_key"]?.takeIf { it.isNotBlank() }
                ?: processId
                ?: "dl_${System.currentTimeMillis()}"
            val outputFile = File(outputDir, "media_${baseId}.$ext")
            val cancelCheck = { processId != null && !activeProcesses.contains(processId) }

            if (audioUrl != null) {
                val tempVideoFile = File(outputDir, "temp_v_${baseId}.part")
                val tempAudioFile = File(outputDir, "temp_a_${baseId}.part")
                var shouldCleanupParts = false

                try {
                    val videoSuccess = segmentedDownloader.downloadWithStats(
                        streamUrl = url,
                        targetFile = tempVideoFile,
                        userAgent = userAgent,
                        rules = rules,
                        maxBytesPerSec = maxBytesPerSec,
                        maxConnectionsOverride = maxConnectionsOverride,
                        globalBandwidthController = if (useGlobalLimiter) globalBandwidthController else null,
                        isCancelled = cancelCheck
                    ) { progress, downloaded, total, eta, speedStr ->
                        onProgressWithStats(progress * 0.90f, downloaded, total, eta, speedStr)
                    }
                    if (!videoSuccess.first) {
                        // Preserve .part/.seg for transient network failures so retry can resume;
                        // DownloadWorker cleans up explicitly on CANCELLED.
                        return@withContext EngineResult(1, "", videoSuccess.second)
                    }

                    val audioSuccess = segmentedDownloader.downloadWithStats(
                        streamUrl = audioUrl,
                        targetFile = tempAudioFile,
                        userAgent = userAgent,
                        rules = rules,
                        maxBytesPerSec = maxBytesPerSec,
                        maxConnectionsOverride = maxConnectionsOverride,
                        globalBandwidthController = if (useGlobalLimiter) globalBandwidthController else null,
                        isCancelled = cancelCheck
                    ) { progress, downloaded, total, eta, speedStr ->
                        onProgressWithStats(90f + (progress * 0.07f), downloaded, total, eta, speedStr)
                    }

                    if (audioSuccess.first && tempAudioFile.exists() && tempAudioFile.length() > 0L) {
                        onProgressWithStats(98f, outputFile.length(), 0L, 1L, "Mesclando áudio/vídeo...")
                        val muxed = muxVideoAndAudio(tempVideoFile, tempAudioFile, outputFile, ext, processId)
                        if (muxed && outputFile.exists() && outputFile.length() > 0L) {
                            shouldCleanupParts = true
                        } else {
                            outputFile.delete()
                            tempVideoFile.renameTo(outputFile)
                            shouldCleanupParts = true
                        }
                    } else if (!cancelCheck()) {
                        tempAudioFile.delete()
                        tempVideoFile.renameTo(outputFile)
                        shouldCleanupParts = true
                    } else {
                        return@withContext EngineResult(1, "", audioSuccess.second)
                    }
                } finally {
                    if (shouldCleanupParts) {
                        tempVideoFile.delete()
                        File(tempVideoFile.parentFile, "${tempVideoFile.name}.seg").delete()
                        tempAudioFile.delete()
                        File(tempAudioFile.parentFile, "${tempAudioFile.name}.seg").delete()
                    }
                }
            } else {
                val targetHeight = options["target_height"]?.toIntOrNull() ?: 0
                val dlWeight = if (targetHeight > 0) 0.85f else 1.0f
                val result = segmentedDownloader.downloadWithStats(
                    streamUrl = url,
                    targetFile = outputFile,
                    userAgent = userAgent,
                    rules = rules,
                    maxBytesPerSec = maxBytesPerSec,
                    maxConnectionsOverride = maxConnectionsOverride,
                    globalBandwidthController = if (useGlobalLimiter) globalBandwidthController else null,
                    isCancelled = cancelCheck
                ) { progress, downloaded, total, eta, speedStr ->
                    onProgressWithStats(progress * dlWeight, downloaded, total, eta, speedStr)
                }
                if (!result.first) {
                    return@withContext EngineResult(1, "", result.second)
                }
            }

            val targetHeight = options["target_height"]?.toIntOrNull() ?: 0
            if (targetHeight > 0 && ext.equals("mp4", ignoreCase = true) && outputFile.exists()) {
                val upscaledTemp = File(outputDir, "temp_up_${baseId}.part")
                try {
                    val didUpscale = VideoUpscaler.upscaleIfNeeded(
                        inputFile = outputFile,
                        outputFile = upscaledTemp,
                        targetShortSide = targetHeight,
                        shouldCancel = cancelCheck
                    ) { upProg ->
                        onProgressWithStats(85f + (upProg * 0.14f), outputFile.length(), outputFile.length(), 1L, "Processando ${targetHeight}p...")
                    }
                    if (didUpscale && upscaledTemp.exists() && upscaledTemp.length() > 0L) {
                        outputFile.delete()
                        upscaledTemp.renameTo(outputFile)
                    } else {
                        upscaledTemp.delete()
                    }
                } finally {
                    if (upscaledTemp.exists()) upscaledTemp.delete()
                }
            }

            val shouldExtractAudio = options["extract_audio"] == "true"
            if (shouldExtractAudio && outputFile.exists()) {
                val audioOnlyTemp = File(outputDir, "temp_audio_${baseId}.part")
                try {
                    onProgressWithStats(98f, outputFile.length(), outputFile.length(), 1L, "Extraindo áudio...")
                    val didExtract = extractAudioTrack(outputFile, audioOnlyTemp, processId)
                    if (didExtract && audioOnlyTemp.exists() && audioOnlyTemp.length() > 0L) {
                        outputFile.delete()
                        audioOnlyTemp.renameTo(outputFile)
                    } else {
                        audioOnlyTemp.delete()
                    }
                } finally {
                    if (audioOnlyTemp.exists()) audioOnlyTemp.delete()
                }
            }

            val finalLen = if (outputFile.exists()) outputFile.length() else 0L
            onProgressWithStats(100f, finalLen, finalLen, 0L, "Concluído")
            EngineResult(0, "Download completed successfully: ${outputFile.absolutePath}", "")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.e("Erro em DownloadEngine.execute", "DownloadEngine", e)
            EngineResult(1, "", e.message ?: "Unknown error during download")
        } finally {
            if (processId != null) {
                activeProcesses.remove(processId)
            }
        }
    }

    private fun muxVideoAndAudio(
        videoFile: File,
        audioFile: File,
        outputFile: File,
        ext: String,
        processId: String? = null
    ): Boolean {
        var videoExtractor: MediaExtractor? = null
        var audioExtractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        try {
            videoExtractor = MediaExtractor().apply { setDataSource(videoFile.absolutePath) }
            audioExtractor = MediaExtractor().apply { setDataSource(audioFile.absolutePath) }

            var videoFormat: MediaFormat? = null
            for (i in 0 until videoExtractor.trackCount) {
                val format = videoExtractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("video/")) {
                    videoExtractor.selectTrack(i)
                    videoFormat = format
                    break
                }
            }

            var audioFormat: MediaFormat? = null
            for (i in 0 until audioExtractor.trackCount) {
                val format = audioExtractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioExtractor.selectTrack(i)
                    audioFormat = format
                    break
                }
            }

            if (videoFormat == null || audioFormat == null) {
                return false
            }

            val muxerFormat = if (ext.equals("webm", ignoreCase = true)) {
                MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
            } else {
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            }

            muxer = MediaMuxer(outputFile.absolutePath, muxerFormat)
            val videoTrackIndex = muxer.addTrack(videoFormat)
            val audioTrackIndex = muxer.addTrack(audioFormat)
            muxer.start()
            muxerStarted = true

            val buffer = ByteBuffer.allocateDirect(2 * 1024 * 1024)
            val bufferInfo = MediaCodec.BufferInfo()

            while (true) {
                if (processId != null && !activeProcesses.contains(processId)) {
                    return false
                }
                buffer.clear()
                val sampleSize = videoExtractor.readSampleData(buffer, 0)
                val sampleTime = videoExtractor.sampleTime
                if (sampleSize < 0 || sampleTime < 0) break
                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = sampleTime
                bufferInfo.flags = if ((videoExtractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(videoTrackIndex, buffer, bufferInfo)
                videoExtractor.advance()
            }

            while (true) {
                if (processId != null && !activeProcesses.contains(processId)) {
                    return false
                }
                buffer.clear()
                val sampleSize = audioExtractor.readSampleData(buffer, 0)
                val sampleTime = audioExtractor.sampleTime
                if (sampleSize < 0 || sampleTime < 0) break
                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = sampleTime
                bufferInfo.flags = if ((audioExtractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(audioTrackIndex, buffer, bufferInfo)
                audioExtractor.advance()
            }

            muxer.stop()
            muxerStarted = false
            return outputFile.exists() && outputFile.length() > 0L
        } catch (e: Exception) {
            AppLogger.w("Muxing falhou (${e.message}), mantendo stream de vídeo", "DownloadEngine")
            return false
        } finally {
            try { videoExtractor?.release() } catch (_: Exception) {}
            try { audioExtractor?.release() } catch (_: Exception) {}
            try {
                if (muxerStarted) muxer?.stop()
            } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
        }
    }

    private fun extractAudioTrack(
        inputFile: File,
        outputFile: File,
        processId: String? = null
    ): Boolean {
        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        try {
            extractor = MediaExtractor().apply { setDataSource(inputFile.absolutePath) }
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            var hasVideo = false
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                } else if (mime.startsWith("video/")) {
                    hasVideo = true
                }
            }

            if (!hasVideo && audioTrackIndex >= 0) {
                return false
            }

            if (audioTrackIndex < 0 || audioFormat == null) return false
            extractor.selectTrack(audioTrackIndex)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxerTrack = try {
                muxer.addTrack(audioFormat)
            } catch (e: Exception) {
                val cleanFormat = MediaFormat.createAudioFormat(
                    audioFormat.getString(MediaFormat.KEY_MIME) ?: MediaFormat.MIMETYPE_AUDIO_AAC,
                    audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                    audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                )
                if (audioFormat.containsKey("csd-0")) {
                    cleanFormat.setByteBuffer("csd-0", audioFormat.getByteBuffer("csd-0"))
                }
                muxer.addTrack(cleanFormat)
            }
            muxer.start()

            val buffer = ByteBuffer.allocateDirect(256 * 1024)
            val bufferInfo = MediaCodec.BufferInfo()
            var lastPts = -1L
            var skippedNegative = 0

            while (true) {
                if (processId != null && !activeProcesses.contains(processId)) {
                    return false
                }
                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime < 0 && skippedNegative < 10) {
                    skippedNegative++
                    extractor.advance()
                    continue
                }
                val safePts = if (sampleTime <= lastPts) lastPts + 1000L else sampleTime
                lastPts = safePts
                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = safePts
                bufferInfo.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0

                buffer.position(0)
                buffer.limit(sampleSize)
                muxer.writeSampleData(muxerTrack, buffer, bufferInfo)
                extractor.advance()
            }

            muxer.stop()
            return outputFile.exists() && outputFile.length() > 0L
        } catch (e: Exception) {
            AppLogger.e("Erro ao extrair áudio de vídeo: ${e.message}", "DownloadEngine", e)
            return false
        } finally {
            try { muxer?.release() } catch (_: Exception) {}
            try { extractor?.release() } catch (_: Exception) {}
        }
    }

    fun cancel(processId: String?) {
        if (processId != null) {
            activeProcesses.remove(processId)
        }
    }
}
