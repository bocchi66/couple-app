package com.er.forever.core.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import java.io.File
import kotlin.random.Random

private object CardNoiseTextures {
    val matteSandGrain: ImageBitmap by lazy { buildNoiseBitmap(size = 128, seed = 307, contrast = 88) }

    private fun buildNoiseBitmap(size: Int, seed: Int, contrast: Int): ImageBitmap {
        val rng = Random(seed)
        val pixels = IntArray(size * size)
        val half = contrast / 2
        for (i in pixels.indices) {
            val delta = rng.nextInt(contrast) - half
            val v = (128 + delta).coerceIn(0, 255)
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
 * 区分「无 / 模糊 / 液态玻璃 / 磨砂」4 种单选质感，并支持强度调节。
 */
@Composable
fun BoxScope.HomeCardBackgroundLayers(
    style: HomeCardStyle,
    textColors: ResolvedCardTextColors,
    defaultGradient: Brush,
    shape: Shape
) {
    val intensity = style.effectIntensity.coerceIn(0.2f, 1.0f)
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

    // 液态玻璃分支：使用 Kyant0/AndroidLiquidGlass (Backdrop) 实现实时折射 + 边缘色散
    if (style.effect == HomeCardEffect.LIQUID_GLASS) {
        val glassIntensity = style.effectIntensity.coerceIn(0f, 1.0f)
        val glassBlur = (22f * glassIntensity).dp
        val appBgBackdrop = LocalBgBackdrop.current
        val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val isDarkCard = textColors.needsDarkScrim || (style.bgType == HomeCardBgType.DEFAULT && isDarkTheme)
        val tintColor = if (isDarkCard) {
            Color(0xFF1F1618).copy(alpha = 0.10f + 0.34f * glassIntensity)
        } else {
            Color.White.copy(alpha = 0.08f + 0.36f * glassIntensity)
        }
        val rimBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDarkCard) 0.44f else 0.78f),
                Color.White.copy(alpha = if (isDarkCard) 0.14f else 0.24f)
            )
        )

        if (style.bgType == HomeCardBgType.DEFAULT && appBgBackdrop != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBackdrop(
                        backdrop = appBgBackdrop,
                        shape = { shape },
                        effects = {
                            vibrancy()
                            if (glassBlur.value > 0.5f) {
                                blur(glassBlur.toPx())
                            }
                            lens(
                                refractionHeight = (6f + 16f * glassIntensity).dp.toPx(),
                                refractionAmount = (10f + 34f * glassIntensity).dp.toPx(),
                                depthEffect = true,
                                chromaticAberration = true
                            )
                        },
                        onDrawSurface = { drawRect(tintColor) }
                    )
                    .border(width = 1.2.dp, brush = rimBrush, shape = shape)
            )
            return
        }

        val cardBackdrop = rememberLayerBackdrop()
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(cardBackdrop)
        ) {
            RenderCardBaseLayer(
                style = style,
                defaultGradient = defaultGradient,
                baseModifier = Modifier.matchParentSize()
            )
            if (style.bgType == HomeCardBgType.COLOR) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f + 0.24f * glassIntensity),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.2f, size.height * 0.2f),
                            radius = size.maxDimension * 0.75f
                        ),
                        center = Offset(size.width * 0.2f, size.height * 0.2f),
                        radius = size.maxDimension * 0.75f
                    )
                }
            }
        }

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

        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBackdrop(
                    backdrop = cardBackdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        if (glassBlur.value > 0.5f) {
                            blur(glassBlur.toPx())
                        }
                        lens(
                            refractionHeight = (6f + 16f * glassIntensity).dp.toPx(),
                            refractionAmount = (10f + 34f * glassIntensity).dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    onDrawSurface = { drawRect(tintColor) }
                )
                .border(width = 1.2.dp, brush = rimBrush, shape = shape)
        )
        return
    }

    val blurRadius = when (style.effect) {
        HomeCardEffect.NONE -> 0.dp
        HomeCardEffect.BLUR -> (8f + 20f * intensity).dp
        HomeCardEffect.LIQUID_GLASS -> 0.dp
        HomeCardEffect.MATTE -> (4f + 10f * intensity).dp
    }

    val bgModifier = Modifier
        .matchParentSize()
        .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)

    // 1. 基础背景层（默认 / 纯色 / 渐变 / 相册图）
    RenderCardBaseLayer(
        style = style,
        defaultGradient = defaultGradient,
        baseModifier = bgModifier
    )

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
        if (style.effect == HomeCardEffect.MATTE) {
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
    } else if (style.effect == HomeCardEffect.MATTE) {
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

@Composable
private fun RenderCardBaseLayer(
    style: HomeCardStyle,
    defaultGradient: Brush,
    baseModifier: Modifier
) {
    when (style.bgType) {
        HomeCardBgType.DEFAULT -> {
            Box(modifier = baseModifier.background(defaultGradient))
        }
        HomeCardBgType.COLOR -> {
            val solid = parseColorOrDefault(style.colorHex, Color(0xFFFDE8EC))
            Box(modifier = baseModifier.background(solid))
        }
        HomeCardBgType.GRADIENT -> {
            val option = HOME_CARD_GRADIENTS.firstOrNull { it.key == style.gradientKey }
                ?: HOME_CARD_GRADIENTS.first()
            Box(
                modifier = baseModifier.background(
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
                    modifier = baseModifier
                )
            } else {
                Box(modifier = baseModifier.background(defaultGradient))
            }
        }
    }
}
