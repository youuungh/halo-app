package com.ninezero.halo.feature.update.domain.model

import java.io.File

/** 업데이트 APK 다운로드 진행 */
sealed interface UpdateDownload {
    data class Progress(val downloadedBytes: Long, val totalBytes: Long) : UpdateDownload
    data class Done(val file: File) : UpdateDownload
}
