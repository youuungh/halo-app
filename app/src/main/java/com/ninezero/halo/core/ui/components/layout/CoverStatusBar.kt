package com.ninezero.halo.core.ui.components.layout

import android.app.Activity
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.graphics.get
import androidx.core.view.WindowCompat
import com.ninezero.halo.core.ui.components.media.loadTinyBitmap
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme

private const val BRIGHT_LUMA = 0.6f
private const val DARK_LUMA = 0.35f

private const val TOP_SHADE_ALPHA = 0.25f
private val TopShadeHeight = 120.dp

// 화면 전환 중 이전 화면이 상태바 색을 바꾸지 않게
private var statusBarOwner: Any? = null

/** 커버 사진 위 버튼·상태바가 보이게 하는 어두운 막 */
@Composable
fun CoverTopShade() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(TopShadeHeight)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = TOP_SHADE_ALPHA), Color.Transparent)))
    )
}

/** 커버 사진 위 상태바 아이콘 색 */
@Composable
fun CoverStatusBarIcons(enabled: Boolean, darkIcons: Boolean) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    DisposableEffect(enabled, darkIcons, isDark, view) {
        if (!enabled) return@DisposableEffect onDispose {}
        val window = (view.context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val insetsController = WindowCompat.getInsetsController(window, view)
        val owner = Any()
        statusBarOwner = owner
        insetsController.isAppearanceLightStatusBars = darkIcons
        onDispose {
            if (statusBarOwner === owner) {
                statusBarOwner = null
                insetsController.isAppearanceLightStatusBars = !isDark
            }
        }
    }
}

/** 상태바 아이콘 색을 정하는 사진 밝기 */
class CoverLuma(top: Float, bottom: Float) {
    val isTopBright = top > BRIGHT_LUMA
    val isBottomDark = bottom < DARK_LUMA
}

/** 사진 위아래 밝기, 재기 전엔 null */
@Composable
fun rememberCoverLuma(url: String?): CoverLuma? {
    val context = LocalContext.current
    val luma by produceState<CoverLuma?>(initialValue = null, url) {
        val bitmap = url?.let { context.loadTinyBitmap(it) } ?: return@produceState
        value = CoverLuma(top = bitmap.rowLuma(0), bottom = bitmap.rowLuma(bitmap.height - 1))
    }
    return luma
}

private fun Bitmap.rowLuma(y: Int): Float =
    (0 until width).map { x -> Color(this[x, y]).luma() }.average().toFloat()

private fun Color.luma(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue
