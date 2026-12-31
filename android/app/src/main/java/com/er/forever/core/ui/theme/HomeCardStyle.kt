package com.er.forever.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlinx.serialization.Serializable

@Serializable
enum class HomeCardLayout(val label: String) {
    CLASSIC("经典居中"),
    POSTER_STATS("双人画报"),
    EDITORIAL("杂志大数字"),
    COMPACT("紧凑横幅")
}

@Serializable
enum class HomeCardBgType(val label: String) {
    DEFAULT("默认"),
    IMAGE("相册图片"),
    COLOR("纯色"),
    GRADIENT("渐变色")
}

@Serializable
enum class HomeCardTextColorMode(val label: String) {
    AUTO("自动适配"),
    CUSTOM("自定义")
}

@Serializable
enum class HomeCardEffect(val label: String) {
    NONE("无"),
    BLUR("模糊"),
    LIQUID_GLASS("液态玻璃"),
    MATTE("磨砂")
}

@Serializable
data class HomeCardStyle(
    val layout: HomeCardLayout = HomeCardLayout.CLASSIC,
    val bgType: HomeCardBgType = HomeCardBgType.DEFAULT,
    val colorHex: String = "#FDE8EC",
    val gradientKey: String = "rose_mist",
    val imagePath: String = "",
    val imageLuminance: Float = 0.5f,
    val effect: HomeCardEffect = HomeCardEffect.NONE,
    val effectIntensity: Float = 0.65f,
    val textColorMode: HomeCardTextColorMode = HomeCardTextColorMode.AUTO,
    val customTextColorHex: String = "#3D2C2E"
) {
    fun summaryText(): String {
        val base = when (bgType) {
            HomeCardBgType.DEFAULT -> "跟随主题默认"
            HomeCardBgType.IMAGE -> if (imagePath.isNotBlank()) "相册自定义图片" else "相册图片（未选择）"
            HomeCardBgType.COLOR -> "纯色 $colorHex"
            HomeCardBgType.GRADIENT -> HOME_CARD_GRADIENTS.firstOrNull { it.key == gradientKey }?.name ?: "预设渐变"
        }
        val parts = buildList {
            if (layout != HomeCardLayout.CLASSIC) add(layout.label)
            add(base)
            if (effect != HomeCardEffect.NONE) add(effect.label)
        }
        return parts.joinToString(" · ")
    }
}

data class HomeCardColorOption(
    val hex: String,
    val name: String
)

data class HomeCardGradientOption(
    val key: String,
    val name: String,
    val colors: List<Long>
)

val HOME_CARD_SOLID_COLORS = listOf(
    HomeCardColorOption("#FDE8EC", "雾玫瑰"),
    HomeCardColorOption("#FCE7F3", "樱花粉"),
    HomeCardColorOption("#FFF1E6", "奶杏色"),
    HomeCardColorOption("#E8F3EE", "薄荷雾"),
    HomeCardColorOption("#E7EFFB", "晴空蓝"),
    HomeCardColorOption("#EFE8FA", "暮色紫"),
    HomeCardColorOption("#2A1A1D", "深酒红"),
    HomeCardColorOption("#1E293B", "星夜蓝"),
    HomeCardColorOption("#33292A", "焦糖棕")
)

val HOME_CARD_GRADIENTS = listOf(
    HomeCardGradientOption("rose_mist", "雾粉朝霞", listOf(0xFFFDE8EC, 0xFFF7D1D8)),
    HomeCardGradientOption("sunset_peach", "蜜桃晚霞", listOf(0xFFFFD6C9, 0xFFF7A8B8)),
    HomeCardGradientOption("aurora_violet", "极光微醺", listOf(0xFFE0C3FC, 0xFF8EC5FC)),
    HomeCardGradientOption("ocean_breeze", "海风轻拂", listOf(0xFFC2E9FB, 0xFFA1C4FD)),
    HomeCardGradientOption("mint_tea", "青提气泡", listOf(0xFFD4FC79, 0xFF96E6A1)),
    HomeCardGradientOption("warm_amber", "暖阳琥珀", listOf(0xFFF6D365, 0xFFFDA085)),
    HomeCardGradientOption("midnight_star", "仲夏夜空", listOf(0xFF232526, 0xFF414345)),
    HomeCardGradientOption("velvet_wine", "丝绒红酒", listOf(0xFF511D2C, 0xFF9A3B52))
)

val HOME_CARD_TEXT_COLORS = listOf(
    HomeCardColorOption("#FFFFFF", "纯白"),
    HomeCardColorOption("#3D2C2E", "可可深棕"),
    HomeCardColorOption("#B5666E", "豆沙粉"),
    HomeCardColorOption("#FDE68A", "暖金"),
    HomeCardColorOption("#1F2937", "墨灰"),
    HomeCardColorOption("#FCE7F3", "浅樱")
)

fun parseColorOrDefault(hex: String, fallback: Color): Color {
    return runCatching {
        val cleaned = hex.trim().removePrefix("#")
        val value = when (cleaned.length) {
            6 -> 0xFF000000L or cleaned.toLong(16)
            8 -> cleaned.toLong(16)
            else -> return fallback
        }
        Color(value)
    }.getOrDefault(fallback)
}

fun computeColorLuminance(color: Color): Float = color.luminance()

data class ResolvedCardTextColors(
    val primary: Color,
    val title: Color,
    val subtitle: Color,
    val heart: Color,
    val needsDarkScrim: Boolean,
    val needsLightScrim: Boolean
)

fun resolveCardTextColors(
    style: HomeCardStyle,
    defaultPrimary: Color,
    defaultTitle: Color,
    defaultSubtitle: Color
): ResolvedCardTextColors {
    if (style.textColorMode == HomeCardTextColorMode.CUSTOM) {
        val custom = parseColorOrDefault(style.customTextColorHex, defaultTitle)
        val isDarkText = computeColorLuminance(custom) < 0.45f
        return ResolvedCardTextColors(
            primary = custom,
            title = custom,
            subtitle = custom.copy(alpha = 0.82f),
            heart = if (isDarkText) Color(0xFFE15B72) else Color(0xFFFF7A93),
            needsDarkScrim = style.bgType == HomeCardBgType.IMAGE && !isDarkText,
            needsLightScrim = style.bgType == HomeCardBgType.IMAGE && isDarkText
        )
    }

    if (style.bgType == HomeCardBgType.DEFAULT) {
        return ResolvedCardTextColors(
            primary = defaultPrimary,
            title = defaultTitle,
            subtitle = defaultSubtitle,
            heart = defaultPrimary,
            needsDarkScrim = false,
            needsLightScrim = false
        )
    }

    val rawLuminance = when (style.bgType) {
        HomeCardBgType.DEFAULT -> 0.8f
        HomeCardBgType.COLOR -> computeColorLuminance(parseColorOrDefault(style.colorHex, Color(0xFFFDE8EC)))
        HomeCardBgType.GRADIENT -> {
            val colors = HOME_CARD_GRADIENTS.firstOrNull { it.key == style.gradientKey }?.colors
                ?: HOME_CARD_GRADIENTS.first().colors
            colors.map { Color(it).luminance() }.average().toFloat()
        }
        HomeCardBgType.IMAGE -> style.imageLuminance.coerceIn(0f, 1f)
    }

    val effectiveLuminance = when (style.effect) {
        HomeCardEffect.LIQUID_GLASS -> (rawLuminance * 0.84f + 0.16f * style.effectIntensity).coerceIn(0f, 1f)
        HomeCardEffect.MATTE -> (rawLuminance * 0.76f + 0.24f * style.effectIntensity).coerceIn(0f, 1f)
        else -> rawLuminance
    }

    val useLightText = effectiveLuminance < 0.56f
    return if (useLightText) {
        ResolvedCardTextColors(
            primary = Color.White,
            title = Color.White,
            subtitle = Color.White.copy(alpha = 0.88f),
            heart = Color(0xFFFF7A93),
            needsDarkScrim = style.bgType == HomeCardBgType.IMAGE,
            needsLightScrim = false
        )
    } else {
        ResolvedCardTextColors(
            primary = Color(0xFF2A1C1F),
            title = Color(0xFF2A1C1F),
            subtitle = Color(0xFF5A4246),
            heart = Color(0xFFD94A64),
            needsDarkScrim = false,
            needsLightScrim = style.bgType == HomeCardBgType.IMAGE
        )
    }
}
