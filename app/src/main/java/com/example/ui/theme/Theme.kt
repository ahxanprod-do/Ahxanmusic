package com.example.ui.theme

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

@Immutable
data class GlassConfig(
    val enabled: Boolean = true,
    val tintAmount: Float = 0.35f,
    val isDark: Boolean = true,
    val scrollLongText: Boolean = true,
    val accent: ThemeAccent = ThemeAccent.DEFAULT
)

val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

private val AhxanShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AhxanMusicTheme(
    darkTheme: Boolean = true,
    accent: ThemeAccent = ThemeAccent.DEFAULT,
    useSystemFont: Boolean = false,
    liquidGlassEnabled: Boolean = true,
    liquidGlassTint: Float = 0.35f,
    scrollLongText: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent.primary,
            onPrimary = Color(0xFF04101A),
            primaryContainer = accent.secondary.copy(alpha = 0.25f),
            onPrimaryContainer = TextPrimaryDark,
            secondary = AhxanBlue,
            onSecondary = TextPrimaryDark,
            tertiary = AhxanRed,
            onTertiary = TextPrimaryDark,
            background = ObsidianBg,
            onBackground = TextPrimaryDark,
            surface = ObsidianSurface,
            onSurface = TextPrimaryDark,
            surfaceVariant = ObsidianCard,
            onSurfaceVariant = TextSecondaryDark,
            outline = GlassBorderDark,
            outlineVariant = Color(0x18FFFFFF)
        )
    } else {
        lightColorScheme(
            primary = accent.secondary,
            onPrimary = Color.White,
            primaryContainer = accent.primary.copy(alpha = 0.22f),
            onPrimaryContainer = TextPrimaryLight,
            secondary = AhxanBlue,
            onSecondary = Color.White,
            tertiary = AhxanRed,
            onTertiary = Color.White,
            background = LightBg,
            onBackground = TextPrimaryLight,
            surface = LightSurface,
            onSurface = TextPrimaryLight,
            surfaceVariant = LightCard,
            onSurfaceVariant = TextSecondaryLight,
            outline = Color(0x280F172A),
            outlineVariant = Color(0x140F172A)
        )
    }

    val glassConfig = GlassConfig(
        enabled = liquidGlassEnabled,
        tintAmount = liquidGlassTint.coerceIn(0f, 1f),
        isDark = darkTheme,
        scrollLongText = scrollLongText,
        accent = accent
    )

    CompositionLocalProvider(LocalGlassConfig provides glassConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAhxanTypography(useSystemFont),
            shapes = AhxanShapes,
            content = content
        )
    }
}
