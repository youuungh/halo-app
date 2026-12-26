package com.ninezero.halo.feature.main.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.glass.barGlass
import com.ninezero.halo.core.ui.components.modifiers.floatAboveNavigationBar
import com.ninezero.halo.core.ui.components.modifiers.popClick
import com.ninezero.halo.core.ui.components.modifiers.rememberDropMotion
import com.ninezero.halo.core.ui.components.navigation.BottomBarDefaults
import com.ninezero.halo.core.ui.components.navigation.BottomBarSideButton
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.feature.main.presentation.MainTab
import com.ninezero.halo.feature.main.presentation.components.liquidtabs.DampedDragAnimation
import com.ninezero.halo.feature.main.presentation.components.liquidtabs.InteractiveHighlight
import com.ninezero.halo.feature.main.presentation.components.liquidtabs.LiquidNavTab
import com.ninezero.halo.feature.main.presentation.components.liquidtabs.rememberLensFlex
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeSourceSelection
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

private const val TAB_ICONS_KEY = "bottom_bar_icons"
private const val BAR_GLASS_KEY = "bottom_bar_glass"

// 바 유리에는 탭 아이콘이 비치지 않게 화면만
private val ScreenOnly = HazeSourceSelection.Behind.where { it.key != TAB_ICONS_KEY }
private val IconsOnly = HazeSourceSelection.Behind.where { it.key == TAB_ICONS_KEY }

// 칩 위아래 여백과 같은 값
private val TabInset = 7.dp
private val ChipInset = 4.dp
private val ChipOverhang = 3.dp  // 칩이 탭보다 양옆으로 넓은 폭
private val LensLift = 8.dp  // 누를 때 칩이 커지는 폭
private val LensShadowRoom = 12.dp
private val BarPressGrowth = 14.6.dp  // 누르는 동안 바가 넓어지는 폭
private const val LENS_MAGNIFY = 0.23f
private const val TAP_SETTLE_MILLIS = 300L

data class BottomNavItem(
    val tab: MainTab,
    val title: String,
    @param:DrawableRes val selectedIconRes: Int,
    @param:DrawableRes val unselectedIconRes: Int,
    val showBadge: Boolean = false
)

private fun navItems(hasUnreadMessage: Boolean) = listOf(
    BottomNavItem(MainTab.FEED, "피드", R.drawable.ic_home_filled, R.drawable.ic_home),
    BottomNavItem(MainTab.EXPLORE, "탐색", R.drawable.ic_explore_filled, R.drawable.ic_explore),
    BottomNavItem(MainTab.CREATE, "글쓰기", R.drawable.ic_add, R.drawable.ic_add),
    BottomNavItem(MainTab.CHAT, "메시지", R.drawable.ic_message_filled, R.drawable.ic_message, hasUnreadMessage),
    BottomNavItem(MainTab.PROFILE, "프로필", R.drawable.ic_profile_filled, R.drawable.ic_profile)
)

@Composable
fun BottomNavBar(
    selectedTab: MainTab,
    hasUnreadMessage: Boolean,
    onTabSelected: (MainTab) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    sideButton: BottomBarSideButton? = null
) {
    val items = navItems(hasUnreadMessage)
    val tabsCount = items.size
    val selectedIndex = items.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
    val shape = RoundedCornerShape(percent = 50)

    val backdrop = MaterialTheme.colorScheme.background
    val isDark = LocalIsDarkTheme.current

    val animationScope = rememberCoroutineScope()

    val latestOnTabSelected = rememberUpdatedState(onTabSelected)
    val latestSelectedIndex = rememberUpdatedState(selectedIndex)

    val tabsContent: @Composable RowScope.(restingIndex: Int) -> Unit = { restingIndex ->
        items.forEachIndexed { index, item ->
            LiquidNavTab(onClick = { onTabSelected(item.tab) }) {
                Box(modifier = Modifier.popClick()) {
                    // 렌즈가 떠 있는 동안 채워진 아이콘은 렌즈 안에만
                    val res = if (index == restingIndex) item.selectedIconRes else item.unselectedIconRes
                    TabIcon(res, contentDescription = item.title, showBadge = item.showBadge)
                }
            }
        }
    }

    // 옆 버튼이 나오는 만큼 바가 줄어듦
    val sideButtonMotion = rememberDropMotion(visible = sideButton != null)
    // 안쪽에서 만든 누름 정도를 바깥 바에서도 읽기 위한 상태
    val pressState = remember { mutableStateOf({ 0f }) }

    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        Box(
            modifier = modifier
                .floatAboveNavigationBar()
                .padding(horizontal = BottomBarDefaults.HorizontalMargin)
                .fillMaxWidth()
                .height(BottomBarDefaults.PillHeight)
        ) {
            val barModifier = Modifier
                .fillMaxSize()
                .padding(end = SideButtonSlot * sideButtonMotion.separation.value.coerceIn(0f, 1f))
            val growthPx = with(LocalDensity.current) { BarPressGrowth.toPx() }
            var barWidth by remember { mutableFloatStateOf(1f) }
            val barScale = { 1f + growthPx * pressState.value() / barWidth }
            Box(barModifier.onSizeChanged { barWidth = it.width.toFloat().coerceAtLeast(1f) })

            // 바 유리, 렌즈에도 비치도록 블러 소스로 등록
            Box(Modifier.fillMaxSize().hazeSource(hazeState, zIndex = 0.5f, key = BAR_GLASS_KEY)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .barGlass(HazeInput.Sources(hazeState, ScreenOnly)) { size ->
                            bottomBarGlass(size, sideButtonMotion, barScale(), isDark, backdrop)
                        }
                )
            }

            BoxWithConstraints(
                modifier = barModifier.graphicsLayer {
                    scaleX = barScale()
                    scaleY = barScale()
                },
                contentAlignment = Alignment.CenterStart
            ) {
                val density = LocalDensity.current
                val insetPx = with(density) { TabInset.toPx() * 2f }
                val tabWidth = (constraints.maxWidth.toFloat() - insetPx) / tabsCount
                val latestTabWidth = rememberUpdatedState(tabWidth)  // 바 너비가 바뀌어도 최신 값 사용
                val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr

                val dampedDrag = remember(animationScope) {
                    DampedDragAnimation(
                        animationScope = animationScope,
                        initialValue = selectedIndex.toFloat(),
                        valueRange = 0f..(tabsCount - 1).toFloat(),
                        onDragStarted = { position ->
                            val x = if (isLtr) position.x else constraints.maxWidth - position.x
                            val pressed = ((x - insetPx / 2f) / latestTabWidth.value).toInt().coerceIn(0, tabsCount - 1)
                            if (pressed != targetValue.fastRoundToInt()) pressTo(pressed.toFloat())
                        },
                        onDragStopped = {
                            val target = targetValue.fastRoundToInt().coerceIn(0, tabsCount - 1)
                            val targetTab = items[target].tab
                            val currentIndex = latestSelectedIndex.value
                            when {
                                // 글쓰기 탭은 선택되지 않으므로 원래 위치로
                                !hasMoved && targetTab == MainTab.CREATE -> animateToValue(currentIndex.toFloat())
                                // 누르다 취소하면 원래 위치로
                                !hasMoved -> animationScope.launch {
                                    delay(TAP_SETTLE_MILLIS)
                                    val selected = latestSelectedIndex.value
                                    if (!isDragging && selected != targetValue.fastRoundToInt()) animateToValue(selected.toFloat())
                                }
                                targetTab != MainTab.CREATE && target != currentIndex ->
                                    latestOnTabSelected.value(targetTab)
                                // 같은 탭을 다시 누름
                                target == currentIndex -> {
                                    animateToValue(currentIndex.toFloat())
                                    latestOnTabSelected.value(items[currentIndex].tab)
                                }
                                // 원래 위치로
                                else -> animateToValue(currentIndex.toFloat())
                            }
                        },
                        onDrag = { dragAmount ->
                            val delta = dragAmount.x / latestTabWidth.value * if (isLtr) 1f else -1f
                            val last = (tabsCount - 1).toFloat()
                            val over = max(-targetValue, targetValue - last)
                            // 끝을 넘어가면 덜 움직임
                            val outward = (targetValue < 0f && delta < 0f) || (targetValue > last && delta > 0f)
                            updateValue(targetValue + if (outward) delta * 0.3f * (1f - over / 0.5f).coerceAtLeast(0f) else delta)
                        }
                    )
                }
                LaunchedEffect(selectedIndex) {
                    dampedDrag.animateToValue(selectedIndex.toFloat())
                }
                SideEffect { pressState.value = { dampedDrag.barPress } }
                // 렌즈가 놓인 탭, 떠 있으면 -1
                val restingIndex by remember(dampedDrag) {
                    derivedStateOf { if (dampedDrag.pressProgress > 0.02f) -1 else dampedDrag.value.fastRoundToInt() }
                }

                val interactiveHighlight = remember(animationScope, isDark) {
                    InteractiveHighlight(
                        animationScope = animationScope,
                        // 라이트는 이미 밝아 빛을 약하게
                        strength = if (isDark) 1f else 0.35f,
                        position = { size ->
                            val width = latestTabWidth.value
                            Offset(
                                if (isLtr) (dampedDrag.value + 0.5f) * width + insetPx / 2f
                                else size.width - (dampedDrag.value + 0.5f) * width - insetPx / 2f,
                                size.height / 2f
                            )
                        }
                    )
                }

                // 탭 아이콘
                Row(
                    Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .then(interactiveHighlight.modifier)
                        // 바 어디를 눌러도 그 탭으로 이동
                        .then(dampedDrag.modifier)
                        // 드래그보다 먼저 받아야 빛이 유지됨
                        .then(interactiveHighlight.gestureModifier)
                        .padding(horizontal = TabInset),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabsContent(restingIndex)
                }

                // 렌즈 안에만 보이는 채워진 아이콘
                Row(
                    Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .fillMaxSize()
                        .hazeSource(hazeState, zIndex = 1f, key = TAB_ICONS_KEY)
                        .padding(horizontal = TabInset),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(1f)
                                .graphicsLayer {
                                    scaleX = 1f + LENS_MAGNIFY * dampedDrag.pressProgress
                                    scaleY = scaleX
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            TabIcon(item.selectedIconRes, contentDescription = null, showBadge = item.showBadge)
                        }
                    }
                }

                // 선택된 탭 표시, 누르면 투명한 렌즈로 바뀜
                val chipWidth = with(density) { tabWidth.toDp() } + ChipOverhang * 2
                val barWidthPx = constraints.maxWidth.toFloat()
                // 렌즈의 왼쪽 위치, 바 밖으로 나가지 않음
                val chipLeft = {
                    val start = with(density) { (TabInset - ChipOverhang).toPx() } + dampedDrag.value * tabWidth
                    if (isLtr) start else barWidthPx - start - with(density) { chipWidth.toPx() }
                }
                val flex = rememberLensFlex(
                    position = { dampedDrag.value * latestTabWidth.value / density.density },
                    width = chipWidth.value,
                    height = (BottomBarDefaults.PillHeight - ChipInset * 2).value,
                    tracking = { dampedDrag.isDragging }
                )
                Box(
                    Modifier
                        .padding(horizontal = TabInset - ChipOverhang)
                        .graphicsLayer {
                            translationX = dampedDrag.value * tabWidth * if (isLtr) 1f else -1f
                        }
                        .width(chipWidth)
                        .fillMaxHeight()
                        .padding(vertical = ChipInset)
                        .graphicsLayer {
                            scaleX = flex.scaleX
                            scaleY = flex.scaleY
                            translationX = flex.driftX * flex.scaleX * this.density * if (isLtr) 1f else -1f
                        }
                        .selectionLens(HazeInput.Sources(hazeState, ScreenOnly), outset = LensLift + LensShadowRoom) { size ->
                            val lift = dampedDrag.pressProgress
                            SelectionLens(liftedLens(size, lift, chipLeft(), barWidthPx), lift, isDark, backdrop)
                        }
                        .lensContent(HazeInput.Sources(hazeState, IconsOnly), outset = LensLift) { size ->
                            val lift = dampedDrag.pressProgress
                            LensContent(lens = liftedLens(size, lift, chipLeft(), barWidthPx), lift = lift, backdrop = backdrop)
                        }
                )
            }

            SideButtonIcon(
                sideButton = sideButton,
                motion = sideButtonMotion,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}

@Composable
private fun TabIcon(@DrawableRes iconRes: Int, contentDescription: String?, showBadge: Boolean) {
    BadgedBox(badge = { if (showBadge) Badge() }) {
        Icon(painterResource(iconRes), contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onSurface)
    }
}

/** [lift]만큼 커진 렌즈, 바 밖으로는 나가지 않음 */
private fun Density.liftedLens(size: Size, lift: Float, chipLeft: Float, barWidth: Float): Rect {
    val lens = Rect(Offset.Zero, size).inflate(LensLift.toPx() * lift)
    return Rect(
        left = lens.left.coerceAtLeast(min(-chipLeft, 0f)),
        top = lens.top,
        right = lens.right.coerceAtMost(max(barWidth - chipLeft, size.width)),
        bottom = lens.bottom
    )
}

@HaloLightDarkPreview
@Composable
private fun BottomNavBarPreview() {
    HaloTheme {
        BottomNavBar(
            selectedTab = MainTab.FEED,
            hasUnreadMessage = false,
            onTabSelected = {},
            hazeState = remember { HazeState() }
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun BottomNavBarWithBadgePreview() {
    HaloTheme {
        BottomNavBar(
            selectedTab = MainTab.CHAT,
            hasUnreadMessage = true,
            onTabSelected = {},
            hazeState = remember { HazeState() }
        )
    }
}
