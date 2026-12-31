package com.er.forever.core.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.er.forever.R
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
enum class AppBackgroundType(val displayName: String) {
    NONE("默认纯色"),
    GRID_PAPER("方格纸"),
    DOT_PAPER("点阵纸"),
    PRESET_1("预设 1"),
    PRESET_2("预设 2"),
    PRESET_3("预设 3"),
    CUSTOM_IMAGE("自定义")
}

@Serializable
data class AppBackgroundStyle(
    val type: AppBackgroundType = AppBackgroundType.NONE,
    val customImagePath: String = "",
    val scrimAlpha: Float = 0.35f
) {
    val hasCustomBackground: Boolean
        get() = type != AppBackgroundType.NONE &&
            (type != AppBackgroundType.CUSTOM_IMAGE || customImagePath.isNotBlank())
}

val LocalAppBackgroundStyle = compositionLocalOf { AppBackgroundStyle() }

@Composable
fun AppBackgroundLayer(
    style: AppBackgroundStyle,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    val isDark = bgColor.luminance() < 0.5f
    val onBgColor = MaterialTheme.colorScheme.onBackground
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val liquidGlass = LocalLiquidGlassEnabled.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        when (style.type) {
            AppBackgroundType.NONE -> {
                if (liquidGlass) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    primaryContainer.copy(alpha = if (isDark) 0.55f else 0.72f),
                                    bgColor,
                                    secondaryContainer.copy(alpha = if (isDark) 0.50f else 0.65f)
                                )
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = if (isDark) 0.28f else 0.24f),
                                    bgColor.copy(alpha = 0f)
                                ),
                                center = Offset(size.width * 0.18f, size.height * 0.16f),
                                radius = size.maxDimension * 0.48f
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.16f),
                            radius = size.maxDimension * 0.48f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = if (isDark) 0.22f else 0.18f),
                                    bgColor.copy(alpha = 0f)
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.78f),
                                radius = size.maxDimension * 0.52f
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.78f),
                            radius = size.maxDimension * 0.52f
                        )
                    }
                }
            }

            AppBackgroundType.GRID_PAPER -> {
                val patternScale = (1f - style.scrimAlpha).coerceIn(0.18f, 1f)
                val lineColor = (if (isDark) primaryColor else onBgColor).copy(
                    alpha = (if (isDark) 0.24f else 0.14f) * patternScale
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stepPx = 22.dp.toPx()
                    val strokePx = 0.75.dp.toPx()
                    var x = stepPx
                    while (x < size.width) {
                        drawLine(
                            color = lineColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = strokePx
                        )
                        x += stepPx
                    }
                    var y = stepPx
                    while (y < size.height) {
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = strokePx
                        )
                        y += stepPx
                    }
                }
            }

            AppBackgroundType.DOT_PAPER -> {
                val patternScale = (1f - style.scrimAlpha).coerceIn(0.18f, 1f)
                val dotColor = (if (isDark) primaryColor else onBgColor).copy(
                    alpha = (if (isDark) 0.28f else 0.20f) * patternScale
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stepPx = 20.dp.toPx()
                    val radiusPx = 1.35.dp.toPx()
                    var y = stepPx / 2f
                    while (y < size.height) {
                        var x = stepPx / 2f
                        while (x < size.width) {
                            drawCircle(
                                color = dotColor,
                                radius = radiusPx,
                                center = Offset(x, y)
                            )
                            x += stepPx
                        }
                        y += stepPx
                    }
                }
            }

            AppBackgroundType.PRESET_1,
            AppBackgroundType.PRESET_2,
            AppBackgroundType.PRESET_3 -> {
                val resId = when (style.type) {
                    AppBackgroundType.PRESET_1 -> R.drawable.app_bg_preset_1
                    AppBackgroundType.PRESET_2 -> R.drawable.app_bg_preset_2
                    AppBackgroundType.PRESET_3 -> R.drawable.app_bg_preset_3
                    else -> R.drawable.app_bg_preset_1
                }
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                val scrim = if (isDark) {
                    (0.38f + style.scrimAlpha * 0.48f).coerceIn(0.35f, 0.88f)
                } else {
                    (0.12f + style.scrimAlpha * 0.68f).coerceIn(0.10f, 0.85f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgColor.copy(alpha = scrim))
                )
            }

            AppBackgroundType.CUSTOM_IMAGE -> {
                val file = style.customImagePath.takeIf { it.isNotBlank() }?.let(::File)
                if (file != null && file.exists()) {
                    AsyncImage(
                        model = file,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    val scrim = if (isDark) {
                        (0.38f + style.scrimAlpha * 0.48f).coerceIn(0.35f, 0.88f)
                    } else {
                        (0.12f + style.scrimAlpha * 0.68f).coerceIn(0.10f, 0.85f)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgColor.copy(alpha = scrim))
                    )
                }
            }
        }
    }
}
