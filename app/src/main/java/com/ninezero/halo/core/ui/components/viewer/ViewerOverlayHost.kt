package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.ninezero.halo.core.ui.components.modifiers.mediaSharedKey

/** 뷰어 안 뷰어 상태, 열려 있을 때만 저장 */
internal val MediaViewerStateSaver = listSaver(
    save = { viewer ->
        if (!viewer.isVisible) emptyList() else listOf(viewer.initialIndex, viewer.ownerKey, viewer.items.toSaveable())
    },
    restore = { saved ->
        MediaViewerState(
            isVisible = true,
            items = restoreViewerItems(saved[2]),
            initialIndex = saved[0] as Int,
            ownerKey = saved[1] as String?
        )
    }
)

/** 미디어 뷰어 상태 */
class ViewerOverlayHostState {
    companion object {
        val Saver = listSaver(
            save = { host ->
                val viewer = host.mediaViewerState
                if (!viewer.isVisible) {
                    emptyList()
                } else {
                    listOf(host.mediaViewerCurrentIndex, viewer.ownerKey, viewer.items.toSaveable())
                }
            },
            restore = { saved ->
                ViewerOverlayHostState().apply {
                    if (saved.isNotEmpty()) {
                        showMediaViewer(restoreViewerItems(saved[2]), saved[0] as Int, saved[1] as String?)
                    }
                }
            }
        )
    }

    var mediaViewerState by mutableStateOf(MediaViewerState())
        internal set

    var mediaViewerCurrentIndex by mutableIntStateOf(0)
        internal set

    /** 뷰어 표시 중 미디어 키 */
    val activeMediaKey: String?
        get() = if (mediaViewerState.isVisible) {
            mediaViewerState.items.getOrNull(mediaViewerCurrentIndex)
                ?.let { mediaSharedKey(it.url, mediaViewerState.ownerKey) }
        } else null

    /** 동영상 뷰어 표시 여부 */
    val pauseInlineVideo: Boolean
        get() = mediaViewerState.isVisible &&
            mediaViewerState.items.any { it.type == ViewerMediaType.VIDEO }

    fun showMediaViewer(
        items: List<ViewerMediaItem>,
        initialIndex: Int = 0,
        ownerKey: String? = null
    ) {
        mediaViewerCurrentIndex = initialIndex
        mediaViewerState = MediaViewerState(
            isVisible = true,
            items = items,
            initialIndex = initialIndex,
            ownerKey = ownerKey
        )
    }

    /** 리뷰 사진 뷰어 열기 */
    fun showReviewImages(imageUrls: List<String>, initialIndex: Int = 0) {
        showMediaViewer(imageUrls.map { ViewerMediaItem(url = it, canSave = false) }, initialIndex)
    }

    internal fun updateMediaViewerIndex(index: Int) {
        mediaViewerCurrentIndex = index
    }

    fun dismissMediaViewer() {
        // 닫히는 동안 빈 화면이 보이지 않게 내용은 유지
        mediaViewerState = mediaViewerState.copy(isVisible = false)
    }
}

private fun List<ViewerMediaItem>.toSaveable(): List<List<Any?>> =
    map { listOf(it.url, it.thumbnailUrl, it.type.name, it.postId, it.commentId, it.authorName, it.createdAt, it.canSave) }

private fun restoreViewerItems(saved: Any?): List<ViewerMediaItem> = (saved as List<*>).map { item ->
    val fields = item as List<*>
    ViewerMediaItem(
        url = fields[0] as String,
        thumbnailUrl = fields[1] as String?,
        type = ViewerMediaType.valueOf(fields[2] as String),
        postId = fields[3] as Int?,
        commentId = fields[4] as Int?,
        authorName = fields[5] as String?,
        createdAt = fields[6] as Long?,
        canSave = fields[7] as Boolean
    )
}

/** 뷰어 상태, 다른 화면에 다녀와도 유지 */
@Composable
fun rememberViewerOverlayHostState(): ViewerOverlayHostState {
    return rememberSaveable(saver = ViewerOverlayHostState.Saver) { ViewerOverlayHostState() }
}

/** 상위 화면의 뷰어 상태 */
val LocalViewerOverlayHostState = staticCompositionLocalOf<ViewerOverlayHostState?> { null }

@Composable
fun ViewerOverlayHost(
    state: ViewerOverlayHostState,
    sharedTransitionScope: SharedTransitionScope? = null
) {
    MediaViewerOverlay(
        state = state.mediaViewerState,
        onDismiss = { state.dismissMediaViewer() },
        sharedTransitionScope = sharedTransitionScope,
        onPageChanged = { state.updateMediaViewerIndex(it) }
    )
}
