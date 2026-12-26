package com.ninezero.halo.feature.store.presentation.create_product.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ninezero.halo.R

// 접었을 때 이미지 최대 높이, 폭 대비
private const val COLLAPSED_MAX_HEIGHT_RATIO = 1.3f

@Composable
fun EditorDetailImageBlock(
    model: Any?,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
    initialAspectRatio: Float? = null,  // 다시 그릴 때 높이가 튀지 않게 저장해 둔 비율
    onAspectRatioResolved: (Float) -> Unit = {}
) {
    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant
    var aspectRatio by remember(model) { mutableStateOf(initialAspectRatio) }  // width / height
    var expanded by remember(model) { mutableStateOf(false) }

    val heightPerWidth = aspectRatio?.let { if (it > 0f) 1f / it else null }
    val isTall = heightPerWidth != null && heightPerWidth > COLLAPSED_MAX_HEIGHT_RATIO
    val showCollapsed = isTall && !expanded

    val boxRatio = if (showCollapsed) 1f / COLLAPSED_MAX_HEIGHT_RATIO else aspectRatio ?: (1f / COLLAPSED_MAX_HEIGHT_RATIO)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .aspectRatio(boxRatio)
            .clip(MaterialTheme.shapes.medium)
            // 이미지를 누르면 아래에 글 추가
            .pointerInput(Unit) { detectTapGestures { onTap() } }
    ) {
        AsyncImage(
            model = model,
            contentDescription = "상세 이미지",
            modifier = Modifier.fillMaxSize(),
            contentScale = if (showCollapsed) ContentScale.Crop else ContentScale.FillWidth,
            alignment = Alignment.TopCenter,
            onSuccess = { state ->
                val image = state.result.image
                if (image.width > 0 && image.height > 0) {
                    val ratio = image.width.toFloat() / image.height.toFloat()
                    aspectRatio = ratio
                    onAspectRatioResolved(ratio)
                }
            },
            placeholder = ColorPainter(placeholderColor),
            error = ColorPainter(placeholderColor)
        )

        // 펼쳐보기·접기, 세로로 긴 이미지만
        if (isTall) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                        )
                    )
                    .clickable { expanded = !expanded },
                contentAlignment = Alignment.BottomCenter
            ) {
                Row(
                    modifier = Modifier.padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (expanded) "접기" else "펼쳐보기",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        painter = painterResource(
                            if (expanded) R.drawable.ic_chevron_up_small
                            else R.drawable.ic_chevron_down_small
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                }
            }
        }

        // 삭제
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = "이미지 삭제",
                modifier = Modifier.size(14.dp),
                tint = Color.White
            )
        }
    }
}
