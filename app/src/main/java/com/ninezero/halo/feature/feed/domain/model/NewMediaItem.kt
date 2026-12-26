package com.ninezero.halo.feature.feed.domain.model

import android.net.Uri

/** 새로 첨부한 미디어 */
sealed interface NewMediaItem {
    data class Image(val uri: Uri) : NewMediaItem
    data class DirectUpload(val uploadId: Int) : NewMediaItem
}
