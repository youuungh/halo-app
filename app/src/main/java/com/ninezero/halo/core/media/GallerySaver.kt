package com.ninezero.halo.core.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.net.URL

/** URL 원본을 갤러리의 Halo 폴더에 저장 */
suspend fun saveToGallery(context: Context, url: String, isVideo: Boolean): Boolean = withContext(Dispatchers.IO) {
    val collection = if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val directory = if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
    var insertedUri: Uri? = null  // 실패 시 미완성 파일 삭제용
    try {
        val connection = URL(url).openConnection().apply {
            // 무한 대기 방지
            connectTimeout = 30_000
            readTimeout = 30_000
        }
        connection.connect()

        val mimeType = connection.contentType?.substringBefore(';')?.trim()?.takeIf { it.isNotEmpty() }
            ?: if (isVideo) "video/mp4" else "image/jpeg"
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: if (isVideo) "mp4" else "jpg"
        val fileName = "Halo_${System.currentTimeMillis()}.$extension"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$directory/Halo")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val uri = context.contentResolver.insert(collection, values) ?: return@withContext false
        insertedUri = uri
        context.contentResolver.openOutputStream(uri)?.use { output ->
            BufferedInputStream(connection.getInputStream()).use { input ->
                input.copyTo(output)
            }
        }

        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
        true
    } catch (e: CancellationException) {
        insertedUri?.let { context.contentResolver.delete(it, null, null) }
        throw e
    } catch (e: Exception) {
        insertedUri?.let { context.contentResolver.delete(it, null, null) }
        false
    }
}
