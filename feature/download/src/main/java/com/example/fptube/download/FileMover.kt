package br.com.fpagency.fptube.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import br.com.fpagency.fptube.core.AppLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FileMover @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun moveToFinalLocation(
        file: File,
        customTitle: String,
        downloadType: String?,
        locationUri: String? = null
    ): String = withContext(Dispatchers.IO) {
        val safeTitle = sanitizeFileName(customTitle)
        val safeExt = file.extension.replace(Regex("[^A-Za-z0-9]"), "").lowercase().ifBlank { "mp4" }
        val finalFileName = "$safeTitle.$safeExt"

        val isImage = downloadType.equals("image", ignoreCase = true) ||
            downloadType.equals("foto", ignoreCase = true) ||
            safeExt in IMAGE_EXTENSIONS
        val isAudio = !isImage && (
            downloadType.equals("audio", ignoreCase = true) ||
                downloadType.equals("Áudio", ignoreCase = true) ||
                (safeExt in AUDIO_EXTENSIONS && !file.name.contains("video", ignoreCase = true))
            )
        val isVideo = !isImage && !isAudio && (
            downloadType.equals("video", ignoreCase = true) ||
                downloadType.equals("Vídeo", ignoreCase = true) ||
                safeExt in VIDEO_EXTENSIONS
            )

        val mimeType = resolveMimeType(safeExt, isImage, isAudio)

        // 1. SAF (Pasta personalizada com permissão persistida)
        if (!locationUri.isNullOrBlank()) {
            try {
                val treeUri = Uri.parse(locationUri)
                val hasWriteGrant = context.contentResolver.persistedUriPermissions.any {
                    it.uri == treeUri && it.isWritePermission
                }
                if (hasWriteGrant) {
                    AppLogger.i("Movendo via SAF para pasta autorizada", "FileMover")
                    val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
                    val newFile = rootDoc?.createFile(mimeType, finalFileName)
                    if (newFile != null) {
                        try {
                            val outStream = context.contentResolver.openOutputStream(newFile.uri)
                                ?: throw IOException("Falha ao abrir stream SAF")
                            outStream.use { output ->
                                file.inputStream().use { input ->
                                    input.copyTo(output)
                                }
                            }
                            file.delete()
                            return@withContext newFile.uri.toString()
                        } catch (copyError: Exception) {
                            runCatching { newFile.delete() }
                            throw copyError
                        }
                    }
                } else {
                    AppLogger.w("URI SAF sem permissão persistida; usando MediaStore", "FileMover")
                }
            } catch (e: Exception) {
                AppLogger.e("Erro no SAF; recorrendo ao MediaStore", "FileMover", e)
            }
        }

        // 2. MediaStore (Scoped Storage API 30+, sem necessidade de permissões de armazenamento)
        val (collection, relativePath) = when {
            isImage -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_PICTURES}/FPtube"
            isAudio && safeExt != "webm" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MUSIC}/FPtube"
            isVideo -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MOVIES}/FPtube"
            else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DOWNLOADS}/FPtube"
        }

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, finalFileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        var itemUri: Uri? = null
        try {
            itemUri = context.contentResolver.insert(collection, contentValues)
            if (itemUri != null) {
                val outStream = context.contentResolver.openOutputStream(itemUri)
                    ?: throw IOException("Falha ao abrir OutputStream no MediaStore")
                outStream.use { output ->
                    file.inputStream().use { input ->
                        input.copyTo(output)
                    }
                }

                val publishValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                context.contentResolver.update(itemUri, publishValues, null, null)

                file.delete()
                return@withContext itemUri.toString()
            }
        } catch (e: Exception) {
            // Remove entrada órfã marcada como IS_PENDING = 1 para não deixar arquivos fantasmas
            itemUri?.let { pendingUri ->
                runCatching { context.contentResolver.delete(pendingUri, null, null) }
            }
            AppLogger.e("Erro ao salvar via MediaStore", "FileMover", e)
        }

        // 3. Fallback estritamente privado do app (App-specific scoped storage; sem acesso a pastas públicas)
        val privateFallbackDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "FPtube"
        ).apply { mkdirs() }
        val dest = File(privateFallbackDir, finalFileName)
        if (!dest.canonicalPath.startsWith(privateFallbackDir.canonicalPath)) {
            return@withContext file.absolutePath
        }
        return@withContext try {
            file.copyTo(dest, overwrite = true)
            file.delete()
            dest.absolutePath
        } catch (e: Exception) {
            AppLogger.e("Falha no fallback privado", "FileMover", e)
            file.absolutePath
        }
    }

    private fun resolveMimeType(ext: String, isImage: Boolean, isAudio: Boolean): String {
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "ogg" -> "audio/ogg"
            "opus" -> "audio/opus"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "webm" -> "video/webm" // MediaStore de áudio frequentemente rejeita audio/webm
            "mp4" -> if (isAudio) "audio/mp4" else "video/mp4"
            "mkv" -> "video/x-matroska"
            "mov" -> "video/quicktime"
            else -> when {
                isImage -> "image/*"
                isAudio -> "audio/*"
                else -> "video/*"
            }
        }
    }

    companion object {
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif")
        private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "wav", "ogg", "flac", "opus")
        private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "webm", "mov", "3gp", "avi")
        private val UNSAFE_FILENAME_REGEX = Regex("""[\\/:*?"<>|\u0000-\u001F]""")
        private val PATH_TRAVERSAL_REGEX = Regex("""\.{2,}""")

        fun sanitizeFileName(rawTitle: String?): String {
            if (rawTitle.isNullOrBlank()) return "video_${System.currentTimeMillis()}"
            val cleaned = rawTitle
                .replace(UNSAFE_FILENAME_REGEX, "_")
                .replace(PATH_TRAVERSAL_REGEX, "_")
                .trim()
                .trim('.')
            val truncated = if (cleaned.length > 120) cleaned.substring(0, 120).trim() else cleaned
            return truncated.ifBlank { "video_${System.currentTimeMillis()}" }
        }
    }
}
