package com.er.forever.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class ErThemePalette(
    val displayName: String,
    val previewColor: Color
) {
    ROSE("雾粉", Color(0xFFE8A0A8)),
    OCEAN("海盐", Color(0xFF9CB8CC)),
    SAGE("鼠尾草", Color(0xFFA3C1AD)),
    OAT("奶茶", Color(0xFFD1B89E)),
    LAVENDER("丁香", Color(0xFFBDB0D2));

    companion object {
        fun fromKey(key: String?): ErThemePalette {
            return entries.firstOrNull { it.name == key } ?: ROSE
        }
    }
}

enum class ErThemeMode(val displayName: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色");

    companion object {
        fun fromKey(key: String?): ErThemeMode {
            return entries.firstOrNull { it.name == key } ?: SYSTEM
        }
    }
}

fun erLightColorScheme(palette: ErThemePalette): ColorScheme {
    return when (palette) {
        ErThemePalette.ROSE -> lightColorScheme(
            primary = BeanPaste,
            onPrimary = PureWhite,
            primaryContainer = SoftBlushContainer,
            onPrimaryContainer = DeepCocoaText,
            secondary = MistRose,
            onSecondary = DeepCocoaText,
            secondaryContainer = SoftBlushSurface,
            onSecondaryContainer = DeepCocoaText,
            background = WarmWhite,
            onBackground = DeepCocoaText,
            surface = PureWhite,
            onSurface = DeepCocoaText,
            surfaceVariant = SoftBlushSurface,
            onSurfaceVariant = MutedCocoaText,
            outline = SoftOutline,
            error = ErrorLight,
            onError = PureWhite
        )

        ErThemePalette.OCEAN -> lightColorScheme(
            primary = Color(0xFF4F7590),
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFE3EEF5),
            onPrimaryContainer = Color(0xFF203442),
            secondary = Color(0xFF9CB8CC),
            onSecondary = Color(0xFF203442),
            secondaryContainer = Color(0xFFEEF4F8),
            onSecondaryContainer = Color(0xFF203442),
            background = Color(0xFFF6FAFC),
            onBackground = Color(0xFF23323D),
            surface = PureWhite,
            onSurface = Color(0xFF23323D),
            surfaceVariant = Color(0xFFEDF3F7),
            onSurfaceVariant = Color(0xFF5D707E),
            outline = Color(0xFFD3E0E8),
            error = ErrorLight,
            onError = PureWhite
        )

        ErThemePalette.SAGE -> lightColorScheme(
            primary = Color(0xFF5A7D67),
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFE4EFE8),
            onPrimaryContainer = Color(0xFF223529),
            secondary = Color(0xFFA3C1AD),
            onSecondary = Color(0xFF223529),
            secondaryContainer = Color(0xFFEEF5F0),
            onSecondaryContainer = Color(0xFF223529),
            background = Color(0xFFF7FAF8),
            onBackground = Color(0xFF243329),
            surface = PureWhite,
            onSurface = Color(0xFF243329),
            surfaceVariant = Color(0xFFEDF3EE),
            onSurfaceVariant = Color(0xFF5F7266),
            outline = Color(0xFFD3E1D7),
            error = ErrorLight,
            onError = PureWhite
        )

        ErThemePalette.OAT -> lightColorScheme(
            primary = Color(0xFF8C6D53),
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFF3EAE0),
            onPrimaryContainer = Color(0xFF3A2D22),
            secondary = Color(0xFFD1B89E),
            onSecondary = Color(0xFF3A2D22),
            secondaryContainer = Color(0xFFF7F1EA),
            onSecondaryContainer = Color(0xFF3A2D22),
            background = Color(0xFFFAF7F4),
            onBackground = Color(0xFF3A2F27),
            surface = PureWhite,
            onSurface = Color(0xFF3A2F27),
            surfaceVariant = Color(0xFFF3ECE4),
            onSurfaceVariant = Color(0xFF776759),
            outline = Color(0xFFE5DACF),
            error = ErrorLight,
            onError = PureWhite
        )

        ErThemePalette.LAVENDER -> lightColorScheme(
            primary = Color(0xFF7A6899),
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFECE6F5),
            onPrimaryContainer = Color(0xFF2E253D),
            secondary = Color(0xFFBDB0D2),
            onSecondary = Color(0xFF2E253D),
            secondaryContainer = Color(0xFFF3EFF9),
            onSecondaryContainer = Color(0xFF2E253D),
            background = Color(0xFFF9F7FC),
            onBackground = Color(0xFF2F283B),
            surface = PureWhite,
            onSurface = Color(0xFF2F283B),
            surfaceVariant = Color(0xFFF1ECF8),
            onSurfaceVariant = Color(0xFF6A5F7C),
            outline = Color(0xFFE0D7EC),
            error = ErrorLight,
            onError = PureWhite
        )
    }
}

fun erDarkColorScheme(palette: ErThemePalette): ColorScheme {
    return when (palette) {
        ErThemePalette.ROSE -> darkColorScheme(
            primary = MistRose,
            onPrimary = DeepWineBackground,
            primaryContainer = DeepWineContainer,
            onPrimaryContainer = WarmRoseText,
            secondary = PaleRoseAccent,
            onSecondary = DeepWineBackground,
            secondaryContainer = DeepWineSurfaceVariant,
            onSecondaryContainer = WarmRoseText,
            background = DeepWineBackground,
            onBackground = WarmRoseText,
            surface = DeepWineSurface,
            onSurface = WarmRoseText,
            surfaceVariant = DeepWineSurfaceVariant,
            onSurfaceVariant = MutedRoseText,
            outline = DarkOutline,
            error = ErrorDark,
            onError = DeepWineBackground
        )

        ErThemePalette.OCEAN -> darkColorScheme(
            primary = Color(0xFF9CB8CC),
            onPrimary = Color(0xFF162129),
            primaryContainer = Color(0xFF2B4150),
            onPrimaryContainer = Color(0xFFE5EEF4),
            secondary = Color(0xFFC2D7E6),
            onSecondary = Color(0xFF162129),
            secondaryContainer = Color(0xFF263540),
            onSecondaryContainer = Color(0xFFE5EEF4),
            background = Color(0xFF172027),
            onBackground = Color(0xFFE5EEF4),
            surface = Color(0xFF202C35),
            onSurface = Color(0xFFE5EEF4),
            surfaceVariant = Color(0xFF2B3A46),
            onSurfaceVariant = Color(0xFFAEC0CD),
            outline = Color(0xFF475B69),
            error = ErrorDark,
            onError = Color(0xFF162129)
        )

        ErThemePalette.SAGE -> darkColorScheme(
            primary = Color(0xFFA3C1AD),
            onPrimary = Color(0xFF17221B),
            primaryContainer = Color(0xFF2D4335),
            onPrimaryContainer = Color(0xFFE4EFE7),
            secondary = Color(0xFFC4DCCB),
            onSecondary = Color(0xFF17221B),
            secondaryContainer = Color(0xFF26372C),
            onSecondaryContainer = Color(0xFFE4EFE7),
            background = Color(0xFF17201A),
            onBackground = Color(0xFFE4EFE7),
            surface = Color(0xFF202C24),
            onSurface = Color(0xFFE4EFE7),
            surfaceVariant = Color(0xFF2C3B31),
            onSurfaceVariant = Color(0xFFAEBFB4),
            outline = Color(0xFF475A4D),
            error = ErrorDark,
            onError = Color(0xFF17221B)
        )

        ErThemePalette.OAT -> darkColorScheme(
            primary = Color(0xFFD1B89E),
            onPrimary = Color(0xFF241C16),
            primaryContainer = Color(0xFF4A3B2D),
            onPrimaryContainer = Color(0xFFF3ECE4),
            secondary = Color(0xFFE4D1BE),
            onSecondary = Color(0xFF241C16),
            secondaryContainer = Color(0xFF392E25),
            onSecondaryContainer = Color(0xFFF3ECE4),
            background = Color(0xFF211A15),
            onBackground = Color(0xFFF3ECE4),
            surface = Color(0xFF2C231D),
            onSurface = Color(0xFFF3ECE4),
            surfaceVariant = Color(0xFF3A2F27),
            onSurfaceVariant = Color(0xFFC6B8AA),
            outline = Color(0xFF5D4D40),
            error = ErrorDark,
            onError = Color(0xFF241C16)
        )

        ErThemePalette.LAVENDER -> darkColorScheme(
            primary = Color(0xFFBDB0D2),
            onPrimary = Color(0xFF1E1926),
            primaryContainer = Color(0xFF3F3452),
            onPrimaryContainer = Color(0xFFEEEAF5),
            secondary = Color(0xFFD8CEE8),
            onSecondary = Color(0xFF1E1926),
            secondaryContainer = Color(0xFF312A3E),
            onSecondaryContainer = Color(0xFFEEEAF5),
            background = Color(0xFF1B1722),
            onBackground = Color(0xFFEEEAF5),
            surface = Color(0xFF262030),
            onSurface = Color(0xFFEEEAF5),
            surfaceVariant = Color(0xFF332C40),
            onSurfaceVariant = Color(0xFFBDB3CD),
            outline = Color(0xFF524764),
            error = ErrorDark,
            onError = Color(0xFF1E1926)
        )
    }
}
