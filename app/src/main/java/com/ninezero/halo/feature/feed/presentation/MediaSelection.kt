package com.ninezero.halo.feature.feed.presentation

import android.net.Uri
import com.ninezero.halo.core.media.MediaFileReader
import com.ninezero.halo.core.media.MediaUtils

/** 첨부 검사 결과 */
internal class MediaSelection(val validUris: List<Uri>, val errors: List<String>)

/** 크기·동영상 형식이 맞는 첨부만 남김 */
internal fun checkMediaSelection(mediaFileReader: MediaFileReader, uris: List<Uri>, maxSizeBytes: Long): MediaSelection {
    val errors = mutableListOf<String>()
    val validUris = uris.filter { uri ->
        val fileInfo = mediaFileReader.getFileInfo(uri) ?: return@filter false

        if (fileInfo.fileSize > maxSizeBytes) {
            errors += "파일은 최대 10MB까지 업로드 가능합니다"
            return@filter false
        }
        val mimeType = mediaFileReader.resolveMimeType(uri)
        if (mimeType.startsWith("video/") && mimeType !in MediaUtils.ALLOWED_VIDEO_TYPES) {
            errors += "지원하지 않는 동영상 형식입니다"
            return@filter false
        }
        true
    }
    return MediaSelection(validUris, errors)
}
