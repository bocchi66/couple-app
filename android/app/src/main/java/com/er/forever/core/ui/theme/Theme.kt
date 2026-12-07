package com.er.forever.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun ErTheme(
    palette: ErThemePalette = ErThemePalette.ROSE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) erDarkColorScheme(palette) else erLightColorScheme(palette)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ErTypography,
        shapes = ErShapes,
        content = content
    )
}
