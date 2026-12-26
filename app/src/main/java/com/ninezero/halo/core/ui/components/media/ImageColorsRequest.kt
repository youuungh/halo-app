package com.ninezero.halo.core.ui.components.media

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Size
import coil3.toBitmap
import android.graphics.Color as AndroidColor

/** 사진의 색만 남기는 4×4 요청 */
@Composable
fun rememberImageColorsRequest(imageUrl: String): ImageRequest {
    val context = LocalContext.current
    return remember(imageUrl, context) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .memoryCacheKey("$imageUrl#4x4")
            .size(Size(4, 4))
            .precision(Precision.EXACT)
            .crossfade(false)
            .build()
    }
}

/** 바탕·글자에 옅게 쓰는 사진 대표색, 재기 전엔 null */
@Composable
fun rememberImageTone(imageUrl: String?): Color? {
    val context = LocalContext.current
    val tone by produceState<Color?>(initialValue = null, imageUrl) {
        val bitmap = imageUrl?.let { context.loadTinyBitmap(it) } ?: return@produceState
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        fun average(channel: (Int) -> Int) = pixels.map(channel).average().toInt()
        val hsv = FloatArray(3)
        AndroidColor.RGBToHSV(average(AndroidColor::red), average(AndroidColor::green), average(AndroidColor::blue), hsv)
        value = Color.hsv(hue = hsv[0], saturation = (hsv[1] * 1.6f + 0.15f).coerceAtMost(1f), value = 0.62f)
    }
    return tone
}

/** 색·밝기를 재려고 4×4로 줄인 사진 */
internal suspend fun Context.loadTinyBitmap(imageUrl: String): Bitmap? {
    val request = ImageRequest.Builder(this)
        .data(imageUrl)
        .size(4, 4)
        .precision(Precision.EXACT)
        .allowHardware(false)
        .memoryCacheKey("$imageUrl#tiny")
        .build()
    return (imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap()
}
