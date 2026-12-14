package com.er.forever.core.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import java.io.File
import kotlin.random.Random

private object CardNoiseTextures {
    val fineAcrylicNoise: ImageBitmap by lazy { buildNoiseBitmap(size = 128, seed = 101, contrast = 36) }
    val matteSandGrain: ImageBitmap by lazy { buildNoiseBitmap(size = 128, seed = 307, contrast = 88) }

    private fun buildNoiseBitmap(size: Int, seed: Int, contrast: Int): ImageBitmap {
        val rng = Random(seed)
        val pixels = IntArray(size * size)
        val half = contrast / 2
        for (i in pixels.indices) {
            val delta = rng.nextInt(contrast) - half
            val v = (128 + delta).coerceIn(0, 255)
            // 使用黑白灰微粒配合低透明度叠加，适配深色与浅色背景
            val alpha = rng.nextInt(30, 140)
            pixels[i] = (alpha shl 24) or (v shl 16) or (v shl 8) or v
        }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return bmp.asImageBitmap()
    }
}

/**
 * 首页天数卡片 & 设置页实时预览共用的材质渲染层：
 * 区分「无 / 模糊 / 毛玻璃 / 亚克力 / 磨砂」5 种单选质感，并支持强度调节。
 */
@Composable
fun BoxScope.HomeCardBackgroundLayers(
    style: HomeCardStyle,
    textColors: ResolvedCardTextColors,
    defaultGradient: Brush,
    shape: Shape
) {
    val intensity = style.effectIntensity.coerceIn(0.2f, 1.0f)

    val blurRadius = when (style.effect) {
        HomeCardEffect.NONE -> 0.dp
        HomeCardEffect.BLUR -> (8f + 20f * intensity).dp
        HomeCardEffect.FROSTED_GLASS -> (10f + 18f * intensity).dp
        HomeCardEffect.ACRYLIC -> (14f + 22f * intensity).dp
        HomeCardEffect.MATTE -> (4f + 10f * intensity).dp
    }

    val bgModifier = Modifier
        .matchParentSize()
        .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)

    val isSolidBg = style.bgType == HomeCardBgType.COLOR || style.bgType == HomeCardBgType.DEFAULT
    val resolvedBaseColor = when (style.bgType) {
        HomeCardBgType.COLOR -> parseColorOrDefault(style.colorHex, Color(0xFFFDE8EC))
        HomeCardBgType.GRADIENT -> {
            val option = HOME_CARD_GRADIENTS.firstOrNull { it.key == style.gradientKey }
                ?: HOME_CARD_GRADIENTS.first()
            Color(option.colors.first())
        }
        else -> Color(0xFFFDE8EC)
    }

    // 1. 基础背景层（默认 / 纯色 / 渐变 / 相册图）
    when (style.bgType) {
        HomeCardBgType.DEFAULT -> {
            Box(modifier = bgModifier.background(defaultGradient))
        }
        HomeCardBgType.COLOR -> {
            val solid = parseColorOrDefault(style.colorHex, Color(0xFFFDE8EC))
            Box(modifier = bgModifier.background(solid))
        }
        HomeCardBgType.GRADIENT -> {
            val option = HOME_CARD_GRADIENTS.firstOrNull { it.key == style.gradientKey }
                ?: HOME_CARD_GRADIENTS.first()
            Box(
                modifier = bgModifier.background(
                    Brush.linearGradient(colors = option.colors.map { Color(it) })
                )
            )
        }
        HomeCardBgType.IMAGE -> {
            val file = style.imagePath.takeIf { it.isNotBlank() }?.let { File(it) }
            if (file != null && file.exists()) {
                AsyncImage(
                    model = file,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = bgModifier
                )
            } else {
                Box(modifier = bgModifier.background(defaultGradient))
            }
        }
    }

    // 2. 文字可读性压暗/提亮底衬
    if (textColors.needsDarkScrim) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.22f))
        )
    } else if (textColors.needsLightScrim) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.White.copy(alpha = 0.22f))
        )
    }

    // 3. 质感材质叠加层（Android 13+ 启用 AGSL GPU 着色器，低版本自动回退至 Compose 原生材质层）
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && style.effect != HomeCardEffect.NONE) {
        AgslCardEffectOverlay(
            effect = style.effect,
            intensity = intensity,
            baseColor = resolvedBaseColor,
            isSolidBg = isSolidBg,
            isDarkBg = textColors.needsDarkScrim,
            modifier = Modifier.matchParentSize()
        )
        when (style.effect) {
            HomeCardEffect.FROSTED_GLASS -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.78f * intensity),
                                    Color.White.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.50f * intensity)
                                )
                            ),
                            shape = shape
                        )
                )
            }
            HomeCardEffect.ACRYLIC -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.36f + 0.22f * intensity),
                            shape = shape
                        )
                )
            }
            HomeCardEffect.MATTE -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.20f + 0.12f * intensity),
                            shape = shape
                        )
                )
            }
            else -> Unit
        }
    } else when (style.effect) {
        HomeCardEffect.NONE, HomeCardEffect.BLUR -> Unit

        HomeCardEffect.FROSTED_GLASS -> {
            // 毛玻璃（iOS 风格）：通透半透明层 + 左上到右下镜面斜光 + 亮边高光描边
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.White.copy(alpha = 0.12f + 0.14f * intensity))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.40f * intensity),
                                Color.White.copy(alpha = 0.04f),
                                Color.White.copy(alpha = 0.16f * intensity)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.72f * intensity),
                                Color.White.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.48f * intensity)
                            )
                        ),
                        shape = shape
                    )
            )
        }

        HomeCardEffect.ACRYLIC -> {
            // 亚克力（Fluent 风格）：高模糊 + 色彩提亮透出 + 细腻微颗粒噪点 + 锐利边缘描边
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.18f + 0.14f * intensity),
                                Color(0xFFFFF5F7).copy(alpha = 0.10f + 0.10f * intensity)
                            )
                        )
                    )
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shader = ImageShader(
                    image = CardNoiseTextures.fineAcrylicNoise,
                    tileModeX = TileMode.Repeated,
                    tileModeY = TileMode.Repeated
                )
                drawRect(
                    brush = ShaderBrush(shader),
                    alpha = 0.06f + 0.08f * intensity
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.36f + 0.20f * intensity),
                        shape = shape
                    )
            )
        }

        HomeCardEffect.MATTE -> {
            // 磨砂（哑光细砂）：低反射柔雾遮罩 + 明显哑光砂砾纹理 + 柔和哑光边框
            val veilColor = if (textColors.needsDarkScrim) {
                Color(0xFF1F1719).copy(alpha = 0.16f + 0.22f * intensity)
            } else {
                Color(0xFFF6F2F3).copy(alpha = 0.18f + 0.24f * intensity)
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(veilColor)
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shader = ImageShader(
                    image = CardNoiseTextures.matteSandGrain,
                    tileModeX = TileMode.Repeated,
                    tileModeY = TileMode.Repeated
                )
                drawRect(
                    brush = ShaderBrush(shader),
                    alpha = 0.14f + 0.16f * intensity
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.22f + 0.12f * intensity),
                        shape = shape
                    )
            )
        }
    }
}
