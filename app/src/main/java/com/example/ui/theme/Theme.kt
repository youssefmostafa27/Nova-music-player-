package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemePreference {
    OBSIDIAN_DARK,
    HYPER_LIGHT,
    SYSTEM
}

enum class AppLanguage {
    ARABIC,
    ENGLISH
}

data class DynamicArtworkPalette(
    val primary: Color = SadaCrimson,
    val secondary: Color = SadaViolet,
    val tertiary: Color = SadaCyan
)

val LocalDynamicPalette = staticCompositionLocalOf { DynamicArtworkPalette() }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

private val SadaDarkColorScheme = darkColorScheme(
    primary = SadaCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A101B),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = SadaViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF281F4A),
    onSecondaryContainer = Color(0xFFE3D9FF),
    tertiary = SadaCyan,
    onTertiary = Color(0xFF002022),
    background = ObsidianBackground,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianContainer,
    onSurfaceVariant = ObsidianOnSurfaceVariant,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianContainerLow,
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianContainerHigh,
    surfaceContainerHighest = ObsidianContainerHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

private val SadaLightColorScheme = lightColorScheme(
    primary = SadaCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE1E6),
    onPrimaryContainer = Color(0xFF6B0B1A),
    secondary = SadaViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECE6FF),
    onSecondaryContainer = Color(0xFF291463),
    tertiary = Color(0xFF00838F),
    onTertiary = Color.White,
    background = DaylightBackground,
    onBackground = DaylightOnSurface,
    surface = DaylightSurface,
    onSurface = DaylightOnSurface,
    surfaceVariant = DaylightContainer,
    onSurfaceVariant = DaylightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = DaylightContainerLow,
    surfaceContainer = DaylightContainer,
    surfaceContainerHigh = DaylightContainerHigh,
    surfaceContainerHighest = DaylightContainerHighest,
    outline = DaylightOutline,
    outlineVariant = DaylightOutlineVariant
)

val SadaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SadaTheme(
    themePreference: ThemePreference = ThemePreference.OBSIDIAN_DARK,
    language: AppLanguage = AppLanguage.ARABIC,
    dynamicPalette: DynamicArtworkPalette = DynamicArtworkPalette(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themePreference) {
        ThemePreference.OBSIDIAN_DARK -> true
        ThemePreference.HYPER_LIGHT -> false
        ThemePreference.SYSTEM -> systemDark
    }

    val colorScheme = if (useDark) SadaDarkColorScheme else SadaLightColorScheme
    val layoutDirection = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalDynamicPalette provides dynamicPalette,
        LocalIsDarkTheme provides useDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = sadaTypography(language == AppLanguage.ARABIC),
            shapes = SadaShapes,
            content = content
        )
    }
}
