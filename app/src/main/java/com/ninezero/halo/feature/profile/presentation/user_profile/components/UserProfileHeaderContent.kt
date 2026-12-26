package com.ninezero.halo.feature.profile.presentation.user_profile.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.glass.GlassFill
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.glassGrowth
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.text.AnimatedCounter
import com.ninezero.halo.core.ui.theme.HaloGradient
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.core.ui.theme.ProfileSubText
import com.ninezero.halo.feature.profile.domain.model.UserProfile
import dev.chrisbanes.haze.HazeState
import androidx.compose.ui.graphics.Shadow as TextShadow

private val TextInset = 4.dp
private val NameStatsGap = 10.dp
private val StatWidth = 52.dp
private val StatGap = 4.dp
private val BioGap = 14.dp
private val InfoGap = 6.dp
private val ButtonGap = 16.dp
private val ButtonHeight = 44.dp

// 버튼과 탭 사이 간격
private val HeaderBottomGap = 20.dp

// 톱바 이름의 최대 폭, 양옆 버튼과 겹치지 않는 크기
private val TitleMaxWidth = 220.dp

// 톱바 이름이 아래에서 올라오며 나타나는 거리
private val TopBarTitleRise = 8.dp

private const val BIO_MAX_LINES = 3
private const val STAT_PRESSED_ALPHA = 0.08f
private val StatPressedRadius = 14.dp

// 흰 글자가 읽히도록 HaloGradient보다 진하게
private val MembershipFill = GlassFill(Color(0xFF8C84FF), Color(0xFF4D9CF5), Color(0xFF3FAEE6))
private val OnGradientTextShadow = TextShadow(
    color = Color(0xFF283C8C).copy(alpha = 0.3f),
    offset = Offset(0f, 1f),
    blurRadius = 2f
)

private val CheckScaleSpec = spring<Float>(dampingRatio = 0.5f, stiffness = 500f)
private val CheckSizeSpec = spring<IntSize>(dampingRatio = 0.8f, stiffness = 500f)

@Composable
fun UserProfileHeaderContent(
    profile: UserProfile,
    nameTop: Dp,
    hazeState: HazeState,
    onPhotoClick: (() -> Unit)?,
    onFollowClick: () -> Unit,
    onSubscribeClick: () -> Unit,
    onMessageClick: () -> Unit,
    onWebsiteClick: () -> Unit,
    onUnblockClick: () -> Unit,
    onFollowerClick: () -> Unit,
    onFollowingClick: () -> Unit,
    onSubscriberClick: () -> Unit,
    onEditProfileClick: () -> Unit
) {
    val subText = ProfileSubText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // 커버를 누르면 프로필 사진 크게 보기
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(nameTop)
                .then(
                    if (onPhotoClick != null) {
                        Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = onPhotoClick
                        )
                    } else {
                        Modifier
                    }
                )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NameStatsGap)
        ) {
            ProfileName(
                profile = profile,
                subText = subText,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = TextInset)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(StatGap)) {
                HeaderStatItem(count = profile.postCount, label = "포스트")
                HeaderStatItem(
                    count = profile.followerCount,
                    label = "팔로워",
                    onClick = if (profile.isBlocked) null else onFollowerClick
                )
                HeaderStatItem(
                    count = profile.followingCount,
                    label = "팔로잉",
                    onClick = if (profile.isBlocked) null else onFollowingClick
                )
                if (profile.isCreator && profile.subscriberCount != null) {
                    HeaderStatItem(
                        count = profile.subscriberCount,
                        label = "구독자",
                        // 구독자 목록은 내 프로필에서만
                        onClick = if (profile.isOwnProfile) onSubscriberClick else null
                    )
                }
            }
        }

        val hasBio = !profile.bio.isNullOrBlank()
        val hasLocation = !profile.location.isNullOrBlank()
        val hasWebsite = !profile.website.isNullOrBlank()
        if (hasBio || hasLocation || hasWebsite) {
            Spacer(modifier = Modifier.height(BioGap))
            Column(
                modifier = Modifier.padding(horizontal = TextInset),
                verticalArrangement = Arrangement.spacedBy(InfoGap)
            ) {
                if (hasBio) {
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = BIO_MAX_LINES,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasLocation) {
                    ProfileInfoRow(iconRes = R.drawable.ic_location, text = profile.location, color = subText)
                }
                if (hasWebsite) {
                    ProfileInfoRow(
                        iconRes = R.drawable.ic_link,
                        text = profile.website,
                        color = subText,
                        onClick = onWebsiteClick
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(ButtonGap))

        ProfileActionRow(
            profile = profile,
            hazeState = hazeState,
            onFollowClick = onFollowClick,
            onSubscribeClick = onSubscribeClick,
            onMessageClick = onMessageClick,
            onUnblockClick = onUnblockClick,
            onEditProfileClick = onEditProfileClick
        )

        Spacer(modifier = Modifier.height(HeaderBottomGap))
    }
}

@Composable
private fun ProfileName(
    profile: UserProfile,
    subText: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = profile.displayName,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            VerifiedBadge(role = profile.role, size = 20.dp)
        }
        Text(
            text = profile.username,
            style = MaterialTheme.typography.bodyMedium,
            color = subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 팔로우·구독·메시지 버튼 */
@Composable
private fun ProfileActionRow(
    profile: UserProfile,
    hazeState: HazeState,
    onFollowClick: () -> Unit,
    onSubscribeClick: () -> Unit,
    onMessageClick: () -> Unit,
    onUnblockClick: () -> Unit,
    onEditProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ButtonHeight),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (profile.isOwnProfile) {
            GlassActionButton("프로필 편집", hazeState, onEditProfileClick)
        } else {
            if (profile.isBlockedByMe) {
                GlassActionButton("차단 해제", hazeState, onUnblockClick)
            } else {
                FollowActionButton(profile.isFollowing, hazeState, onFollowClick)
            }

            // 구독 버튼, 플랜 있는 크리에이터만
            if (profile.isCreator && profile.hasSubscriptionPlans) {
                MembershipActionButton(profile.isSubscribed, hazeState, onSubscribeClick)
            }

            GlassActionButton("메시지", hazeState, onMessageClick)
        }
    }
}

// 누르면 유리와 함께 커지는 테두리
private fun Modifier.gradientRim(brush: Brush, press: GlassPress): Modifier = drawBehind {
    val growth = glassGrowth(press, size)
    val stroke = 1.dp.toPx()
    val rimSize = Size(size.width + growth.x * 2 - stroke, size.height + growth.y * 2 - stroke)
    drawRoundRect(
        brush = brush,
        topLeft = Offset(stroke / 2 - growth.x, stroke / 2 - growth.y),
        size = rimSize,
        cornerRadius = CornerRadius(rimSize.height / 2),
        style = Stroke(stroke)
    )
}

@Composable
private fun RowScope.ActionButtonFrame(
    hazeState: HazeState,
    onClick: () -> Unit,
    isDarkGlass: Boolean = LocalIsDarkTheme.current,
    fill: GlassFill? = null,
    fillAmount: () -> Float = { 1f },
    rim: Brush? = null,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val press = remember { GlassPress() }
    press.Follow(source)
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .pressGlass(hazeState, press, fill = fill, fillAmount = fillAmount)
            .then(if (rim != null) Modifier.gradientRim(rim, press) else Modifier)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.meltInGlow(press, isDarkGlass),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun ActionLabel(text: String, color: Color, shadow: TextShadow? = null) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(shadow = shadow),
        fontWeight = FontWeight.SemiBold,
        color = color
    )
}

@Composable
private fun RowScope.GlassActionButton(text: String, hazeState: HazeState, onClick: () -> Unit) {
    ActionButtonFrame(hazeState, onClick) {
        ActionLabel(text, MaterialTheme.colorScheme.onSurface)
    }
}

/** 팔로우 버튼, 팔로잉이면 유리로 표시 */
@Composable
private fun RowScope.FollowActionButton(isFollowing: Boolean, hazeState: HazeState, onClick: () -> Unit) {
    val isDark = LocalIsDarkTheme.current
    val ink = MaterialTheme.colorScheme.onSurface
    val duration = if (isFollowing) 220 else 120
    val fillAmount by animateFloatAsState(if (isFollowing) 0f else 1f, tween(duration), label = "followFill")
    val content by animateColorAsState(
        if (isFollowing) ink else MaterialTheme.colorScheme.background,
        tween(duration),
        label = "followContent"
    )

    ActionButtonFrame(
        hazeState = hazeState,
        onClick = onClick,
        // 채운 버튼은 테마와 글자 밝기가 반대
        isDarkGlass = isDark == isFollowing,
        fill = GlassFill(ink),
        fillAmount = { fillAmount }
    ) {
        AnimatedVisibility(
            visible = isFollowing,
            enter = expandHorizontally(CheckSizeSpec) + scaleIn(CheckScaleSpec, initialScale = 0.4f) + fadeIn(),
            exit = shrinkHorizontally(tween(120)) + fadeOut(tween(100))
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(15.dp),
                tint = content
            )
        }
        ActionLabel(if (isFollowing) "팔로잉" else "팔로우", content)
    }
}

/** 멤버십 버튼, 구독 중이면 테두리로 표시 */
@Composable
private fun RowScope.MembershipActionButton(isSubscribed: Boolean, hazeState: HazeState, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    val fillAmount by animateFloatAsState(
        targetValue = if (isSubscribed) 0f else 1f,
        animationSpec = tween(durationMillis = if (isSubscribed) 260 else 120),
        label = "membershipFill"
    )
    val content by animateColorAsState(
        if (isSubscribed) ink else Color.White,
        tween(durationMillis = if (isSubscribed) 260 else 120),
        label = "membershipContent"
    )

    ActionButtonFrame(
        hazeState = hazeState,
        onClick = onClick,
        isDarkGlass = !isSubscribed || LocalIsDarkTheme.current,
        fill = MembershipFill,
        fillAmount = { fillAmount },
        rim = if (isSubscribed) HaloGradient else null
    ) {
        AnimatedContent(
            targetState = isSubscribed,
            transitionSpec = {
                val enter = if (targetState) scaleIn(CheckScaleSpec, initialScale = 0.4f) + fadeIn() else fadeIn(tween(120))
                enter togetherWith fadeOut(tween(80))
            },
            label = "membershipIcon"
        ) { subscribed ->
            if (subscribed) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(15.dp)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(HaloGradient, blendMode = BlendMode.SrcIn)
                        },
                    tint = Color.White
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_sparkle),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(15.dp),
                    tint = Color.White
                )
            }
        }
        ActionLabel(
            text = if (isSubscribed) "구독 중" else "멤버십",
            color = content,
            shadow = if (isSubscribed) null else OnGradientTextShadow
        )
    }
}

/** 헤더가 접히면 톱바 가운데에 나타나는 이름 */
@Composable
internal fun ProfileTopBarTitle(
    profile: UserProfile,
    reveal: () -> Float,
    modifier: Modifier = Modifier
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .widthIn(max = TitleMaxWidth)
            .graphicsLayer {
                val progress = reveal()
                alpha = progress
                translationY = (1f - progress) * TopBarTitleRise.toPx()
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = profile.displayName,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            VerifiedBadge(role = profile.role, size = 16.dp)
        }
        Text(
            text = profile.username,
            style = MaterialTheme.typography.bodySmall,
            color = onSurface.copy(alpha = 0.75f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileInfoRow(
    iconRes: Int,
    text: String,
    color: Color,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = if (onClick != null) {
            Modifier.clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
        } else {
            Modifier
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = color
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeaderStatItem(
    count: Int,
    label: String,
    onClick: (() -> Unit)? = null
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed) STAT_PRESSED_ALPHA else 0f,
        animationSpec = tween(durationMillis = if (isPressed) 100 else 240),
        label = "statPress"
    )

    Column(
        modifier = Modifier
            .widthIn(min = StatWidth)
            .then(
                if (onClick != null) {
                    Modifier
                        .bounceClick()
                        .drawBehind {
                            drawRoundRect(
                                color = ink.copy(alpha = pressAlpha),
                                cornerRadius = CornerRadius(StatPressedRadius.toPx())
                            )
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedCounter(
            count = count,
            style = MaterialTheme.typography.titleLarge,
            color = ink
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
