package com.er.forever.core.ui.theme

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush

private const val AGSL_COMMON_HELPERS = """
    uniform float2 iResolution;
    uniform float iIntensity;
    uniform float iIsSolid;
    uniform float iIsDark;
    uniform float4 iBaseColor;

    float hash21(float2 p) {
        p = fract(p * float2(123.34, 456.21));
        p += dot(p, p + 45.32);
        return fract(p.x * p.y);
    }

    float valueNoise(float2 p) {
        float2 i = floor(p);
        float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        float a = hash21(i);
        float b = hash21(i + float2(1.0, 0.0));
        float c = hash21(i + float2(0.0, 1.0));
        float d = hash21(i + float2(1.0, 1.0));
        return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
    }
"""

private const val BLUR_AGSL = AGSL_COMMON_HELPERS + """
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float k = clamp(iIntensity, 0.2, 1.0);

        // 纯色/默认背景：程序化生成同色系柔光弥散光斑，消除平面单调感
        float lobe1 = smoothstep(0.92, 0.0, length((uv - float2(0.18, 0.16)) * float2(1.0, 1.45)));
        float lobe2 = smoothstep(0.95, 0.0, length((uv - float2(0.84, 0.86)) * float2(1.0, 1.35)));
        float lobe3 = smoothstep(0.75, 0.0, length((uv - float2(0.76, 0.20)) * float2(1.2, 1.2)));

        float3 hiCol = mix(iBaseColor.rgb, float3(1.0, 0.97, 0.98), 0.42);
        float3 shCol = iBaseColor.rgb * 0.72;
        float3 accentCol = mix(iBaseColor.rgb, float3(0.98, 0.78, 0.84), 0.35);

        float3 solidTint = hiCol * lobe1 * 0.55 + accentCol * lobe3 * 0.35 + shCol * lobe2 * 0.45;
        float solidAlpha = (lobe1 * 0.36 + lobe3 * 0.24 + lobe2 * 0.28) * k * iIsSolid;

        // 图片/渐变背景：叠加柔和空气感晕影与中心微光
        float centerBloom = smoothstep(0.85, 0.0, length(uv - float2(0.5, 0.45)));
        float imgAlpha = centerBloom * 0.10 * k * (1.0 - iIsSolid);

        float3 outCol = mix(float3(1.0), solidTint / max(lobe1 * 0.55 + lobe3 * 0.35 + lobe2 * 0.45, 0.001), iIsSolid);
        return half4(half3(outCol), half(clamp(solidAlpha + imgAlpha, 0.0, 0.75)));
    }
"""

private const val FROSTED_GLASS_AGSL = AGSL_COMMON_HELPERS + """
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float k = clamp(iIntensity, 0.2, 1.0);

        // 1. 边缘菲涅尔折射亮带（靠近卡片边缘呈现玻璃厚度感）
        float2 edgeDist = min(uv, 1.0 - uv);
        float minEdge = min(edgeDist.x, edgeDist.y * (iResolution.y / max(iResolution.x, 1.0)));
        float fresnel = pow(clamp(1.0 - minEdge / 0.14, 0.0, 1.0), 2.2);

        // 2. 镜面斜向高光带（左上 -> 右下）
        float diag = uv.x * 0.68 + uv.y * 0.52;
        float specBand = exp(-pow((diag - 0.34) / 0.16, 2.0)) * 0.55
                       + exp(-pow((diag - 0.88) / 0.22, 2.0)) * 0.20;

        // 3. 顶部与左侧受光高光 + 纯色背景下的通透深度渐变
        float topLeftRim = smoothstep(0.55, 0.0, uv.y) * 0.22 + smoothstep(0.45, 0.0, uv.x) * 0.12;
        float solidRefract = smoothstep(1.0, 0.0, uv.y) * 0.22 * iIsSolid;

        float3 glassCol = mix(float3(0.95, 0.97, 1.0), float3(1.0, 0.98, 0.99), uv.x);
        float alpha = (0.10 + specBand * 0.36 + fresnel * 0.26 + topLeftRim * 0.28 + solidRefract) * k;
        return half4(half3(glassCol), half(clamp(alpha, 0.0, 0.72)));
    }
"""

private const val ACRYLIC_AGSL = AGSL_COMMON_HELPERS + """
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float k = clamp(iIntensity, 0.2, 1.0);

        // 1. 双光源色彩提亮透射（Fluent Luminosity 层，避免纯色发灰）
        float glowA = smoothstep(0.95, 0.0, length(uv - float2(0.22, 0.20)));
        float glowB = smoothstep(0.90, 0.0, length(uv - float2(0.82, 0.78)));
        float3 tintA = mix(iBaseColor.rgb, float3(1.0, 0.96, 0.98), 0.52);
        float3 tintB = mix(iBaseColor.rgb, float3(0.92, 0.95, 1.0), 0.38);
        float3 lumCol = mix(tintB, tintA, glowA / max(glowA + glowB, 0.001));

        // 2. GPU 高频蓝噪点微粒（亚克力特有细腻颗粒）
        float grain = hash21(fragCoord) - 0.5;
        float fineGrain = grain * (0.09 + 0.08 * iIsSolid) * k;

        // 3. 温润透光内缘
        float rim = smoothstep(0.25, 0.0, min(uv.y, 1.0 - uv.y)) * 0.10;

        float3 outCol = clamp(lumCol + float3(fineGrain), 0.0, 1.0);
        float baseAlpha = mix(0.14, 0.32, iIsSolid) * k + (glowA * 0.16 + glowB * 0.10 + rim) * k;
        return half4(half3(outCol), half(clamp(baseAlpha, 0.0, 0.68)));
    }
"""

private const val MATTE_AGSL = AGSL_COMMON_HELPERS + """
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float k = clamp(iIntensity, 0.2, 1.0);

        // 1. 双频细砂磨砂肌理（高频砂砾 + 低频微云纹，纯色上也能一眼辨识）
        float fineSand = hash21(fragCoord) - 0.5;
        float coarseSand = valueNoise(fragCoord * 0.35) - 0.5;
        float sandPattern = fineSand * 0.72 + coarseSand * 0.45;

        // 2. 哑光漫反射柔光（无镜面高光，四周轻微压暗突出哑光厚度）
        float vignette = smoothstep(0.25, 0.95, length(uv - float2(0.5, 0.5)));
        float3 frostBase = iIsDark > 0.5
            ? mix(iBaseColor.rgb * 0.82, float3(0.18, 0.14, 0.16), 0.35)
            : mix(iBaseColor.rgb, float3(0.96, 0.94, 0.95), 0.48);

        float grainStrength = (0.18 + 0.12 * iIsSolid) * k;
        float3 outCol = clamp(frostBase + float3(sandPattern * grainStrength) - float3(vignette * 0.08 * k), 0.0, 1.0);
        float alpha = (0.20 + 0.22 * iIsSolid + abs(sandPattern) * 0.16) * k;
        return half4(half3(outCol), half(clamp(alpha, 0.0, 0.74)));
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun AgslCardEffectOverlay(
    effect: HomeCardEffect,
    intensity: Float,
    baseColor: Color,
    isSolidBg: Boolean,
    isDarkBg: Boolean,
    modifier: Modifier = Modifier
) {
    val shaderSource = when (effect) {
        HomeCardEffect.NONE -> return
        HomeCardEffect.BLUR -> BLUR_AGSL
        HomeCardEffect.FROSTED_GLASS -> FROSTED_GLASS_AGSL
        HomeCardEffect.ACRYLIC -> ACRYLIC_AGSL
        HomeCardEffect.MATTE -> MATTE_AGSL
    }

    val shader = remember(effect) {
        runCatching { RuntimeShader(shaderSource) }.getOrNull()
    } ?: return

    Canvas(modifier = modifier) {
        shader.setFloatUniform("iResolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
        shader.setFloatUniform("iIntensity", intensity.coerceIn(0.2f, 1.0f))
        shader.setFloatUniform("iIsSolid", if (isSolidBg) 1f else 0f)
        shader.setFloatUniform("iIsDark", if (isDarkBg) 1f else 0f)
        shader.setFloatUniform(
            "iBaseColor",
            baseColor.red,
            baseColor.green,
            baseColor.blue,
            baseColor.alpha
        )
        drawRect(brush = ShaderBrush(shader))
    }
}
