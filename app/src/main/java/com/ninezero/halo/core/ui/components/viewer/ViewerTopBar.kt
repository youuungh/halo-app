package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.popup.HaloPopupMenu
import com.ninezero.halo.core.ui.components.popup.HaloPopupMenuItem
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toShortDateTime
import dev.chrisbanes.haze.HazeState

/** 뷰어 상단: 닫기·더보기 */
@Composable
internal fun ViewerTopBar(
    hazeState: HazeState,
    item: ViewerMediaItem?,
    showMoreButton: Boolean,  // 동영상은 채팅에서만
    onClose: () -> Unit,
    onSave: (ViewerMediaItem) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var moreButtonHidden by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        ViewerRoundButton(
            hazeState = hazeState,
            icon = R.drawable.ic_close,
            contentDescription = "닫기",
            iconSize = 20.dp,
            size = 36.dp,
            onClick = onClose
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (item?.authorName != null && item.createdAt != null) {
                ViewerAuthorPill(hazeState = hazeState, name = item.authorName, createdAt = item.createdAt)
            }
        }

        if (item != null && showMoreButton) {
            Box {
                // 메뉴가 열려 있으면 버튼 숨김
                val buttonAlpha by animateFloatAsState(
                    targetValue = if (moreButtonHidden) 0f else 1f,
                    animationSpec = if (moreButtonHidden) snap() else tween(durationMillis = 75, delayMillis = 100),
                    label = "moreButton"
                )
                Box(modifier = Modifier.graphicsLayer { alpha = buttonAlpha }) {
                    ViewerRoundButton(
                        hazeState = hazeState,
                        icon = R.drawable.ic_ellipsis_horizontal,
                        contentDescription = "더보기",
                        iconSize = 20.dp,
                        size = 36.dp,
                        onClick = {
                            menuExpanded = true
                            moreButtonHidden = true
                        }
                    )
                }
                if (menuExpanded) {
                    // 뷰어는 항상 어두운 테마
                    HaloTheme(darkTheme = true) {
                        HaloPopupMenu(
                            hazeState = hazeState,
                            onDismiss = { menuExpanded = false },
                            alignment = Alignment.TopEnd,
                            onClosing = { moreButtonHidden = false }
                        ) {
                            HaloPopupMenuItem(
                                text = if (item.type == ViewerMediaType.VIDEO) "동영상 저장" else "이미지 저장",
                                icon = R.drawable.ic_arrow_down_to_line,
                                onClick = { onSave(item) }
                            )
                        }
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.size(36.dp))
        }
    }
}

/** 올린 사람과 시각 */
@Composable
private fun ViewerAuthorPill(hazeState: HazeState, name: String, createdAt: Long) {
    Column(
        modifier = Modifier
            .height(36.dp)
            .viewerGlass(hazeState)
            .padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = name,
            color = Color.White,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = createdAt.toShortDateTime(),
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 10.sp,
            lineHeight = 13.sp,
            maxLines = 1
        )
    }
}
