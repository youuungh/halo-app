package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninezero.halo.core.ui.components.text.AnimatedCounter
import dev.chrisbanes.haze.HazeState

sealed interface ViewerTarget {
    data class Post(val id: Int) : ViewerTarget
    data class Comment(val id: Int) : ViewerTarget
}

/** 뷰어의 반응 버튼·상세 시트, 내용은 앱에서 제공 */
@Stable
interface ViewerContentLayer {
    /** 포스트는 좋아요·댓글·공유, 댓글은 좋아요·답글 */
    @Composable
    fun Actions(target: ViewerTarget, hazeState: HazeState, onCommentClick: () -> Unit)

    /** 시트 본문, 댓글 미디어에는 시트 없음 */
    @Composable
    fun SheetContent(
        target: ViewerTarget,
        nestedScrollConnection: NestedScrollConnection,
        onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit
    )

    /** 화면 이동·옵션 시트·스낵바, 뷰어가 열려 있는 동안 유지 */
    @Composable
    fun Effects(target: ViewerTarget, isSheetOpen: Boolean, snackbarBottomPadding: Dp, onDismissViewer: () -> Unit)
}

val LocalViewerContentLayer = staticCompositionLocalOf<ViewerContentLayer?> { null }

/** 뷰어 하단 유리 알약 */
@Composable
fun ViewerPill(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(32.dp)
            .viewerGlass(hazeState, source)
            .then(if (onClick != null) Modifier.clickable(interactionSource = source, indication = null, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        content = content
    )
}

/** 아이콘과 숫자 알약 */
@Composable
fun ViewerCountPill(
    hazeState: HazeState,
    icon: Painter,
    contentDescription: String,
    count: Int,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    ViewerPill(hazeState = hazeState, onClick = onClick) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier.size(18.dp)
        )
        if (count > 0) {
            AnimatedCounter(
                count = count,
                style = LocalTextStyle.current.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        }
    }
}
