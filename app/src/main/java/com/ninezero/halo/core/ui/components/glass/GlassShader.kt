package com.ninezero.halo.core.ui.components.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path

/** 유리 셰이더의 공통 식, 좌표는 dp */
internal const val GLASS_SHADER = """
uniform shader content;
uniform float2 origin;
uniform float unit;
layout(color) uniform half4 backdrop;

float luma(float3 c) {
    return dot(c, float3(0.2126, 0.7152, 0.0722));
}

float circleMap(float x) {
    x = clamp(x, 0.0, 1.0);
    return 1.0 - sqrt(1.0 - x * x);
}

// 가장자리에서 접히는 정도
float foldMap(float t) {
    return (1.0198039 - sqrt(1.04 - t * t)) / 0.8198039;
}

float sdRoundBox(float2 p, float4 box, float corner) {
    float radius = min(corner, min(box.z, box.w));
    float2 q = abs(p - box.xy) - box.zw + float2(radius);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}

// 둘 사이가 neck보다 좁으면 목으로 이어짐
float sdJoin(float a, float b, float neck) {
    float e = max(neck - abs(a - b), 0.0);
    return min(a, b) - e * e * 0.25 / neck;
}

float3 behind(float2 p) {
    half4 c = content.eval(p * unit + origin);
    return float3(c.rgb) + float3(backdrop.rgb) * (1.0 - c.a);
}

// 색감은 두고 밝기만 옮김
float3 darkGlass(float3 b) {
    float m = luma(b);
    float tone = 0.13 + 0.95 * m - 0.4845 * m * m;
    // 밝은 사진 위에서 흰 글자가 묻히지 않게 밝은 쪽을 누름
    tone = min(tone, 0.36 + (tone - 0.36) * 0.4);
    return clamp(tone + (b - m) * 1.12, 0.0, 1.0);
}

float3 lightGlass(float3 b, float whiteness) {
    float m = luma(b);
    return clamp(m + (1.0 - m) * whiteness + (b - m) * 0.94, 0.0, 1.0);
}
"""

/** px 상자를 셰이더의 상자로 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun RuntimeShader.setBox(name: String, bounds: Rect, unit: Float) {
    setFloatUniform(name, bounds.center.x / unit, bounds.center.y / unit, bounds.width / 2f / unit, bounds.height / 2f / unit)
}

internal fun roundPath(bounds: Rect, corner: Float = bounds.height / 2f): Path =
    Path().apply { addRoundRect(RoundRect(bounds, CornerRadius(corner))) }
