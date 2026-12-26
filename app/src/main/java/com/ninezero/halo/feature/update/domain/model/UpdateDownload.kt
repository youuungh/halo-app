package com.ninezero.halo.feature.update.domain.model

import java.io.File

sealed interface UpdateDownload {
    data class Progress(val downloadedBytes: Long, val totalBytes: Long) : UpdateDownload
    data class Done(val file: File) : UpdateDownload
}
