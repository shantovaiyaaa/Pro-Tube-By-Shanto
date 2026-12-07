package com.shanto.protube.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.shanto.protube.data.model.AppLanguage
import com.shanto.protube.data.model.AppThemeMode

private val ProTubeDarkColorScheme = darkColorScheme(
    primary = ProTubeRed,
    onPrimary = Color.White,
    primaryContainer = ProTubeRedDark,
    onPrimaryContainer = Color.White,
    secondary = DarkOnSurfaceVariant,
    onSecondary = DarkBackground,
    tertiary = ProTubeGold,
    onTertiary = Color.Black,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
)

private val ProTubeLightColorScheme = lightColorScheme(
    primary = ProTubeRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD9),
    onPrimaryContainer = Color(0xFF410004),
    secondary = LightOnSurfaceVariant,
    onSecondary = Color.White,
    tertiary = ProTubeGold,
    onTertiary = Color.Black,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
)

@Composable
fun ProTubeTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    language: AppLanguage = AppLanguage.BENGALI,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) ProTubeDarkColorScheme else ProTubeLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = proTubeTypography(language),
        content = content,
    )
}
