package com.er.forever.core.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ProBadgeStyle(
    val key: String,
    val label: String,
    val bgColors: List<Color>,
    val borderColors: List<Color>,
    val contentColor: Color,
    val shimmerAlpha: Float
) {
    BLACK_GOLD(
        key = "BLACK_GOLD",
        label = "黑金皇冠",
        bgColors = listOf(Color(0xFF2E2414), Color(0xFF17130D), Color(0xFF3E301B)),
        borderColors = listOf(Color(0xFFFCE6A8), Color(0xFFC9933B), Color(0xFFF7DC94)),
        contentColor = Color(0xFFF7DC94),
        shimmerAlpha = 0.24f
    ),
    ROSE_GOLD(
        key = "ROSE_GOLD",
        label = "玫瑰粉金",
        bgColors = listOf(Color(0xFF5C2A3B), Color(0xFF3B1A26), Color(0xFF73354A)),
        borderColors = listOf(Color(0xFFFFD6E3), Color(0xFFE495AE), Color(0xFFFFC2D6)),
        contentColor = Color(0xFFFFE0EA),
        shimmerAlpha = 0.26f
    ),
    AURORA(
        key = "AURORA",
        label = "极光幻彩",
        bgColors = listOf(Color(0xFF1A2B5C), Color(0xFF2E1F5E), Color(0xFF124C5C)),
        borderColors = listOf(Color(0xFF8AF3FF), Color(0xFFC09EFF), Color(0xFF7CE8D8)),
        contentColor = Color(0xFFDDF8FF),
        shimmerAlpha = 0.26f
    ),
    EMERALD_GOLD(
        key = "EMERALD_GOLD",
        label = "鎏金翡翠",
        bgColors = listOf(Color(0xFF10382C), Color(0xFF09221A), Color(0xFF1B4F3E)),
        borderColors = listOf(Color(0xFFF5DC9B), Color(0xFF5FD4AE), Color(0xFFE6C270)),
        contentColor = Color(0xFFE6F8EE),
        shimmerAlpha = 0.24f
    ),
    PLATINUM(
        key = "PLATINUM",
        label = "霜银铂金",
        bgColors = listOf(Color(0xFF3B4352), Color(0xFF242A35), Color(0xFF4E5869)),
        borderColors = listOf(Color(0xFFFFFFFF), Color(0xFFB8C5D6), Color(0xFFE8EFF8)),
        contentColor = Color(0xFFF2F6FC),
        shimmerAlpha = 0.26f
    ),
    SAKURA_STAR(
        key = "SAKURA_STAR",
        label = "樱粉星钻",
        bgColors = listOf(Color(0xFFFFF0F5), Color(0xFFFFD9E8), Color(0xFFFCE7F3)),
        borderColors = listOf(Color(0xFFFF8FB8), Color(0xFFE85D90), Color(0xFFFFA7C7)),
        contentColor = Color(0xFFA82A5B),
        shimmerAlpha = 0.48f
    );

    companion object {
        fun fromKey(key: String?): ProBadgeStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BLACK_GOLD
    }
}

@Composable
fun ProBadge(
    style: ProBadgeStyle = ProBadgeStyle.BLACK_GOLD,
    modifier: Modifier = Modifier,
    text: String = "PRO",
    animated: Boolean = true
) {
    val pillShape = RoundedCornerShape(999.dp)
    val bgBrush = remember(style) { Brush.linearGradient(colors = style.bgColors) }
    val borderBrush = remember(style) { Brush.linearGradient(colors = style.borderColors) }
    val displayText = text.trim().ifBlank { "PRO" }
    val isAsciiOnly = remember(displayText) { displayText.all { it.code < 128 } }

    val shimmerProgress = if (animated) {
        val transition = rememberInfiniteTransition(label = "proBadgeShimmer")
        val value by transition.animateFloat(
            initialValue = -0.7f,
            targetValue = 1.7f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 2200,
                    delayMillis = 1600,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmerX"
        )
        value
    } else {
        -2f
    }

    Row(
        modifier = modifier
            .clip(pillShape)
            .background(bgBrush)
            .then(
                if (animated) {
                    Modifier.drawWithContent {
                        drawContent()
                        val w = size.width
                        val h = size.height
                        if (w > 0f && h > 0f && shimmerProgress in -0.65f..1.65f) {
                            val centerX = w * shimmerProgress
                            val halfBand = w * 0.28f
                            val brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = style.shimmerAlpha),
                                    Color.Transparent
                                ),
                                start = Offset(centerX - halfBand, 0f),
                                end = Offset(centerX + halfBand, h)
                            )
                            drawRect(brush = brush)
                        }
                    }
                } else {
                    Modifier
                }
            )
            .border(1.dp, borderBrush, pillShape)
            .padding(horizontal = 7.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        ProBadgeIcon(style = style)
        Text(
            text = displayText,
            color = style.contentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = if (isAsciiOnly) 0.8.sp else 0.2.sp,
            lineHeight = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProBadgeIcon(style: ProBadgeStyle) {
    val color = style.contentColor
    Canvas(modifier = Modifier.size(11.dp)) {
        val w = size.width
        val h = size.height
        val path = when (style) {
            ProBadgeStyle.BLACK_GOLD -> Path().apply {
                // 皇冠
                moveTo(w * 0.10f, h * 0.78f)
                lineTo(w * 0.06f, h * 0.30f)
                lineTo(w * 0.32f, h * 0.52f)
                lineTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.68f, h * 0.52f)
                lineTo(w * 0.94f, h * 0.30f)
                lineTo(w * 0.90f, h * 0.78f)
                close()
            }
            ProBadgeStyle.ROSE_GOLD -> Path().apply {
                // 爱心
                moveTo(w * 0.50f, h * 0.86f)
                cubicTo(w * 0.14f, h * 0.62f, w * 0.06f, h * 0.36f, w * 0.24f, h * 0.20f)
                cubicTo(w * 0.36f, h * 0.10f, w * 0.48f, h * 0.20f, w * 0.50f, h * 0.32f)
                cubicTo(w * 0.52f, h * 0.20f, w * 0.64f, h * 0.10f, w * 0.76f, h * 0.20f)
                cubicTo(w * 0.94f, h * 0.36f, w * 0.86f, h * 0.62f, w * 0.50f, h * 0.86f)
                close()
            }
            ProBadgeStyle.AURORA -> Path().apply {
                // 四芒星
                moveTo(w * 0.50f, h * 0.06f)
                quadraticTo(w * 0.55f, h * 0.45f, w * 0.94f, h * 0.50f)
                quadraticTo(w * 0.55f, h * 0.55f, w * 0.50f, h * 0.94f)
                quadraticTo(w * 0.45f, h * 0.55f, w * 0.06f, h * 0.50f)
                quadraticTo(w * 0.45f, h * 0.45f, w * 0.50f, h * 0.06f)
                close()
            }
            ProBadgeStyle.EMERALD_GOLD -> Path().apply {
                // 菱形翡翠宝石
                moveTo(w * 0.50f, h * 0.08f)
                lineTo(w * 0.88f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.92f)
                lineTo(w * 0.12f, h * 0.50f)
                close()
            }
            ProBadgeStyle.PLATINUM -> Path().apply {
                // 多面钻石
                moveTo(w * 0.24f, h * 0.16f)
                lineTo(w * 0.76f, h * 0.16f)
                lineTo(w * 0.94f, h * 0.42f)
                lineTo(w * 0.50f, h * 0.88f)
                lineTo(w * 0.06f, h * 0.42f)
                close()
            }
            ProBadgeStyle.SAKURA_STAR -> Path().apply {
                // 五角星
                val cx = w * 0.50f
                val cy = h * 0.52f
                val outerR = w * 0.45f
                val innerR = w * 0.20f
                for (i in 0 until 10) {
                    val angle = (-90.0 + i * 36.0) * PI / 180.0
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
        }
        drawPath(path = path, color = color)
    }
}
