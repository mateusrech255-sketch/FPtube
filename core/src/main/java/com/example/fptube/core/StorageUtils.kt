package br.com.fpagency.fptube.core

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import java.io.File

object StorageUtils {

    fun deleteFile(context: Context, path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            if (path.startsWith("content://")) {
                val uri = Uri.parse(path)
                val deleted = try {
                    context.contentResolver.delete(uri, null, null)
                } catch (sec: SecurityException) {
                    AppLogger.w("Sem permissão de escrita direta sobre URI (ex.: pós-reinstalação): $path", "StorageUtils", sec)
                    0
                }
                if (deleted > 0) return true

                val doc = DocumentFile.fromSingleUri(context, uri)
                doc?.delete() ?: false
            } else {
                val file = File(path)
                if (file.exists()) file.delete() else false
            }
        } catch (e: Exception) {
            AppLogger.e("Erro ao deletar arquivo: $path", "StorageUtils", e)
            false
        }
    }

    fun renameFile(context: Context, path: String?, newName: String): String? {
        if (path.isNullOrBlank()) return null
        return try {
            if (path.startsWith("content://")) {
                val uri = Uri.parse(path)

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, newName)
                }
                try {
                    val updated = context.contentResolver.update(uri, values, null, null)
                    if (updated > 0) return path
                } catch (_: Exception) {
                    // Ignora erro e tenta via DocumentFile
                }

                val doc = DocumentFile.fromSingleUri(context, uri)
                if (doc?.renameTo(newName) == true) {
                    path
                } else null
            } else {
                val file = File(path)
                if (file.exists()) {
                    val ext = file.extension
                    val sanitized = newName.replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_").trim()
                    if (sanitized.isBlank()) return null
                    val finalName = if (sanitized.contains(".") || ext.isBlank()) sanitized else "$sanitized.$ext"
                    val newFile = File(file.parent, finalName)
                    if (file.parentFile?.canonicalPath == newFile.parentFile?.canonicalPath && file.renameTo(newFile)) {
                        newFile.absolutePath
                    } else null
                } else null
            }
        } catch (e: Exception) {
            AppLogger.e("Erro ao renomear arquivo: $path", "StorageUtils", e)
            null
        }
    }
}
