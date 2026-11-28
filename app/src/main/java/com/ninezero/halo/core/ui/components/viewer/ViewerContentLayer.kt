package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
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
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.text.AnimatedCounter
import dev.chrisbanes.haze.HazeState

sealed interface ViewerTarget {
    data class Post(val id: Int) : ViewerTarget
    data class Comment(val id: Int) : ViewerTarget
}

/** 포스트·댓글 미디어 뷰어의 반응 알약·상세 시트, 앱 쪽에서 채움 */
@Stable
interface ViewerContentLayer {
    /** 포스트는 하트·댓글·공유, 댓글은 하트·답글 알약 */
    @Composable
    fun Actions(target: ViewerTarget, hazeState: HazeState, onCommentClick: () -> Unit)

    /** 시트 본문, 목록 스크롤은 시트 끌기에 연결·시트 안 미디어는 뷰어 위에 따로·댓글은 시트 없음 */
    @Composable
    fun SheetContent(
        target: ViewerTarget,
        nestedScrollConnection: NestedScrollConnection,
        onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit
    )

    /** 이동·옵션 시트·스낵바, 뷰어가 열려 있는 동안 항상 */
    @Composable
    fun Effects(target: ViewerTarget, isSheetOpen: Boolean, snackbarBottomPadding: Dp, onDismissViewer: () -> Unit)
}

/** 뷰어 반응 레이어, null이면 알약·시트 없음 */
val LocalViewerContentLayer = staticCompositionLocalOf<ViewerContentLayer?> { null }

/** 뷰어 아래 줄 유리 알약 */
@Composable
fun ViewerPill(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .then(if (onClick != null) Modifier.bounceClick() else Modifier)
            .height(32.dp)
            .viewerGlass(hazeState, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        content = content
    )
}

/** 뷰어 반응 알약: 아이콘 + 0보다 크면 숫자 */
@Composable
fun ViewerCountPill(
    hazeState: HazeState,
    icon: Painter,
    contentDescription: String,
    count: Int,
    onClick: (() -> Unit)?,
    tint: Color = Color.White
) {
    ViewerPill(hazeState = hazeState, onClick = onClick) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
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
