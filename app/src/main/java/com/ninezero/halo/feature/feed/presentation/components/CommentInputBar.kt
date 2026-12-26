package com.ninezero.halo.feature.feed.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.glass.FIELD_WHITENESS
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.NoGrowth
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.floatAboveNavigationBar
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.feature.feed.domain.model.Comment
import dev.chrisbanes.haze.HazeState

@Composable
fun CommentInputBar(
    targetAuthorName: String?,
    replyTo: Comment?,
    hazeState: HazeState,
    onInputClick: () -> Unit,
    onCancelReply: () -> Unit,
    modifier: Modifier = Modifier,
    actionText: String = "댓글",
    disabledText: String? = null
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val source = remember { MutableInteractionSource() }
    val press = remember { GlassPress() }
    press.Follow(source)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .blockTouches()
            .haloBlur(hazeState, HaloBlurs.fadeUp(backgroundColor))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .floatAboveNavigationBar()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounceClick(enabled = disabledText == null)
                    .pressGlass(hazeState, press, backgroundColor, whiteness = FIELD_WHITENESS, growth = NoGrowth)
                    .clickable(
                        enabled = disabledText == null,
                        interactionSource = source,
                        indication = null,
                        onClick = onInputClick
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = disabledText ?: replyTo?.let {
                        "${it.author.name}님에게 답글 남기기"
                    } ?: targetAuthorName?.let {
                        "${it}님에게 $actionText 남기기"
                    } ?: "${actionText}을 입력하세요",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                    modifier = Modifier.meltInGlow(press, LocalIsDarkTheme.current)
                )
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CommentInputBarEmptyPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "개발자님에게 댓글 남기기",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CommentInputBarReplyPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "사용자1님에게 답글 남기기",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
