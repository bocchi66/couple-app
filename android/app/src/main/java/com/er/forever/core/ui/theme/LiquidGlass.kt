package com.er.forever.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlinx.serialization.Serializable

@Serializable
data class LiquidGlassStyle(
    val enabled: Boolean = false,
    val blurDp: Float = 18f,
    val refraction: Float = 0.55f,
    val surfaceOpacity: Float = 0.45f,
    val chromaticAberration: Boolean = true
)

val LocalLiquidGlassEnabled = compositionLocalOf { false }
val LocalLiquidGlassStyle = compositionLocalOf { LiquidGlassStyle() }
val LocalBgBackdrop = compositionLocalOf<Backdrop?> { null }
val LocalContentBackdrop = compositionLocalOf<Backdrop?> { null }
val LocalLiquidGlassBottomPadding = compositionLocalOf { 0.dp }

@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    backdrop: Backdrop? = LocalBgBackdrop.current,
    isFloatingBar: Boolean = false
): Modifier {
    if (backdrop == null) return this
    val glass = LocalLiquidGlassStyle.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val effectiveBlur = (if (isFloatingBar) (glass.blurDp + 4f) else glass.blurDp).coerceIn(0f, 40f).dp
    val r = glass.refraction.coerceIn(0f, 1f)
    val refractionHeight = ((if (isFloatingBar) 8f else 6f) + r * (if (isFloatingBar) 22f else 18f)).dp
    val refractionAmount = ((if (isFloatingBar) 14f else 10f) + r * (if (isFloatingBar) 44f else 36f)).dp
    val surfaceAlpha = if (isFloatingBar) {
        (glass.surfaceOpacity * 0.80f).coerceIn(0.15f, 0.78f)
    } else {
        glass.surfaceOpacity.coerceIn(0.12f, 0.85f)
    }

    val tintColor = if (isDark) {
        MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha)
    } else {
        Color.White.copy(alpha = surfaceAlpha)
    }
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.34f else 0.74f),
            Color.White.copy(alpha = if (isDark) 0.10f else 0.22f)
        )
    )
    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                if (effectiveBlur.value > 0.5f) {
                    blur(effectiveBlur.toPx())
                }
                if (r > 0.02f) {
                    lens(
                        refractionHeight = refractionHeight.toPx(),
                        refractionAmount = refractionAmount.toPx(),
                        depthEffect = true,
                        chromaticAberration = glass.chromaticAberration
                    )
                }
            },
            onDrawSurface = {
                drawRect(tintColor)
            }
        )
        .border(
            width = 1.dp,
            brush = rimBrush,
            shape = shape
        )
}

@Composable
fun erCardModifier(
    base: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large
): Modifier {
    val enabled = LocalLiquidGlassEnabled.current
    val backdrop = LocalBgBackdrop.current
    return if (enabled && backdrop != null) {
        base.liquidGlassSurface(shape = shape, backdrop = backdrop)
    } else {
        base
    }
}

@Composable
fun erCardContainerColor(
    defaultColor: Color = MaterialTheme.colorScheme.surface
): Color {
    val enabled = LocalLiquidGlassEnabled.current
    val backdrop = LocalBgBackdrop.current
    return if (enabled && backdrop != null) Color.Transparent else defaultColor
}

@Composable
fun LiquidGlassFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val enabled = LocalLiquidGlassEnabled.current
    // Must sample LocalBgBackdrop (never LocalContentBackdrop) because DiaryScreen/HouseScreen live inside contentBackdrop.
    val backdrop = LocalBgBackdrop.current
    if (enabled && backdrop != null) {
        val glass = LocalLiquidGlassStyle.current
        val effectiveBlur = glass.blurDp.coerceIn(0f, 36f).dp
        val r = glass.refraction.coerceIn(0f, 1f)
        val primaryTint = MaterialTheme.colorScheme.primary.copy(
            alpha = (glass.surfaceOpacity * 0.50f).coerceIn(0.14f, 0.42f)
        )
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val rimBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.42f else 0.80f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            )
        )
        Box(
            modifier = modifier
                .size(56.dp)
                .clip(CircleShape)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        vibrancy()
                        if (effectiveBlur.value > 0.5f) {
                            blur(effectiveBlur.toPx())
                        }
                        if (r > 0.02f) {
                            lens(
                                refractionHeight = (8f + r * 18f).dp.toPx(),
                                refractionAmount = (14f + r * 36f).dp.toPx(),
                                depthEffect = true,
                                chromaticAberration = glass.chromaticAberration
                            )
                        }
                    },
                    onDrawSurface = {
                        drawRect(primaryTint)
                    }
                )
                .border(1.dp, rimBrush, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    } else {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    }
}

@Composable
fun LiquidGlassChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabled = LocalLiquidGlassEnabled.current
    val backdrop = LocalBgBackdrop.current
    val shape = RoundedCornerShape(14.dp)
    val chipModifier = if (enabled && backdrop != null) {
        modifier
            .liquidGlassSurface(shape = shape, backdrop = backdrop)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    } else {
        modifier
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
            )
            .then(
                if (!selected) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    }

    Box(
        modifier = chipModifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}
