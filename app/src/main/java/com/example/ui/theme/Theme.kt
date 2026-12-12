package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemePreference

@Immutable
data class NoirGlassTokens(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val specularHighlight: Color,
    val tiktokAccent: Color,
    val instagramAccent: Color,
    val successAccent: Color,
    val warningAccent: Color,
    val errorAccent: Color
)

val LocalNoirGlass = staticCompositionLocalOf {
    NoirGlassTokens(
        isDark = true,
        glassSurface = NoirSurfaceGlassDark,
        glassElevated = NoirSurfaceElevatedDark,
        glassBorder = NoirOutlineDark,
        specularHighlight = NoirHighlightDark,
        tiktokAccent = TikTokCyan,
        instagramAccent = InstagramCoral,
        successAccent = StatusEmerald,
        warningAccent = StatusAmber,
        errorAccent = StatusCrimson
    )
}

private val NoirDarkColorScheme = darkColorScheme(
    primary = PlatinumPrimaryDark,
    onPrimary = PlatinumOnPrimaryDark,
    primaryContainer = NoirSurfaceElevatedDark,
    onPrimaryContainer = NoirInkPrimaryDark,
    secondary = TikTokCyan,
    onSecondary = NoirBgDark,
    secondaryContainer = Color(0xFF0E2B36),
    onSecondaryContainer = TikTokCyan,
    tertiary = InstagramCoral,
    onTertiary = NoirBgDark,
    tertiaryContainer = Color(0xFF33141E),
    onTertiaryContainer = InstagramCoral,
    background = NoirBgDark,
    onBackground = NoirInkPrimaryDark,
    surface = NoirSurfaceDark,
    onSurface = NoirInkPrimaryDark,
    surfaceVariant = NoirSurfaceElevatedDark,
    onSurfaceVariant = NoirInkSecondaryDark,
    outline = NoirOutlineDark,
    error = StatusCrimson,
    onError = Color.White
)

private val NoirLightColorScheme = lightColorScheme(
    primary = ObsidianPrimaryLight,
    onPrimary = ObsidianOnPrimaryLight,
    primaryContainer = NoirSurfaceElevatedLight,
    onPrimaryContainer = NoirInkPrimaryLight,
    secondary = TikTokCyanDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F7FA),
    onSecondaryContainer = TikTokCyanDark,
    tertiary = InstagramCoral,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE4EA),
    onTertiaryContainer = Color(0xFF9F1239),
    background = NoirBgLight,
    onBackground = NoirInkPrimaryLight,
    surface = NoirSurfaceLight,
    onSurface = NoirInkPrimaryLight,
    surfaceVariant = NoirSurfaceElevatedLight,
    onSurfaceVariant = NoirInkSecondaryLight,
    outline = NoirOutlineLight,
    error = StatusCrimson,
    onError = Color.White
)

private val NoirShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NoirSocialTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) NoirDarkColorScheme else NoirLightColorScheme
    val glassTokens = if (useDark) {
        NoirGlassTokens(
            isDark = true,
            glassSurface = NoirSurfaceGlassDark,
            glassElevated = NoirSurfaceElevatedDark,
            glassBorder = NoirOutlineDark,
            specularHighlight = NoirHighlightDark,
            tiktokAccent = TikTokCyan,
            instagramAccent = InstagramCoral,
            successAccent = StatusEmerald,
            warningAccent = StatusAmber,
            errorAccent = StatusCrimson
        )
    } else {
        NoirGlassTokens(
            isDark = false,
            glassSurface = NoirSurfaceGlassLight,
            glassElevated = NoirSurfaceElevatedLight,
            glassBorder = NoirOutlineLight,
            specularHighlight = NoirHighlightLight,
            tiktokAccent = TikTokCyanDark,
            instagramAccent = InstagramCoral,
            successAccent = StatusEmerald,
            warningAccent = StatusAmber,
            errorAccent = StatusCrimson
        )
    }

    CompositionLocalProvider(LocalNoirGlass provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoirTypography,
            shapes = NoirShapes,
            content = content
        )
    }
}
