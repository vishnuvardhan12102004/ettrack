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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class GlassTokens(
    val cardFillTop: Color,
    val cardFillBottom: Color,
    val cardBorderTop: Color,
    val cardBorderBottom: Color,
    val pillFill: Color,
    val navBarFill: Color,
    val ambientTop: Color,
    val ambientBottom: Color,
    val ambientGlow: Color,
    val isDark: Boolean
)

private val DarkGlassTokens = GlassTokens(
    cardFillTop = Color(0xCC132C38),
    cardFillBottom = Color(0xA60B1E28),
    cardBorderTop = Color(0x3DFFFFFF),
    cardBorderBottom = Color(0x1400D1C1),
    pillFill = Color(0x99163240),
    navBarFill = Color(0xEB091A22),
    ambientTop = MidnightCanvas,
    ambientBottom = OceanDepth,
    ambientGlow = Color(0x3300D1C1),
    isDark = true
)

private val LightGlassTokens = GlassTokens(
    cardFillTop = Color(0xECFFFFFF),
    cardFillBottom = Color(0xC9EDF5F8),
    cardBorderTop = Color(0xFFFFFFFF),
    cardBorderBottom = Color(0x38008278),
    pillFill = Color(0xCCF0F6F9),
    navBarFill = Color(0xF2F7FAFC),
    ambientTop = PearlMist,
    ambientBottom = SeaGlassTint,
    ambientGlow = Color(0x22008278),
    isDark = false
)

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }

private val DarkColorScheme = darkColorScheme(
    primary = AuroraTeal,
    onPrimary = MidnightCanvas,
    primaryContainer = AuroraTealSoft,
    onPrimaryContainer = AuroraTeal,
    secondary = SaffronGold,
    onSecondary = MidnightCanvas,
    secondaryContainer = SaffronContainerDark,
    onSecondaryContainer = SaffronGold,
    tertiary = CoralSunset,
    onTertiary = MidnightCanvas,
    tertiaryContainer = CoralContainerDark,
    onTertiaryContainer = CoralSunset,
    background = MidnightCanvas,
    onBackground = TextOnDark,
    surface = OceanDepth,
    onSurface = TextOnDark,
    surfaceVariant = SlateGlass,
    onSurfaceVariant = TextMutedOnDark,
    surfaceContainerLowest = Color(0xFF050E14),
    surfaceContainerLow = OceanDepth,
    surfaceContainer = SlateGlass,
    surfaceContainerHigh = SlateGlassElevated,
    surfaceContainerHighest = Color(0xFF214355),
    outline = OutlineDark,
    outlineVariant = Color(0xFF1D3744)
)

private val LightColorScheme = lightColorScheme(
    primary = AuroraTealDark,
    onPrimary = Color.White,
    primaryContainer = AuroraTealLightContainer,
    onPrimaryContainer = Color(0xFF003B36),
    secondary = SaffronGoldDeep,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainerLight,
    onSecondaryContainer = Color(0xFF472A00),
    tertiary = CoralSunset,
    onTertiary = Color.White,
    tertiaryContainer = CoralContainerLight,
    onTertiaryContainer = Color(0xFF5A1015),
    background = PearlMist,
    onBackground = TextOnLight,
    surface = IceSurface,
    onSurface = TextOnLight,
    surfaceVariant = SeaGlassTint,
    onSurfaceVariant = TextMutedOnLight,
    surfaceContainerLowest = IceSurface,
    surfaceContainerLow = Color(0xFFF7FAFC),
    surfaceContainer = SeaGlassTint,
    surfaceContainerHigh = SoftSlateSurface,
    surfaceContainerHighest = Color(0xFFC9DBE3),
    outline = OutlineLight,
    outlineVariant = Color(0xFFD6E5EC)
)

val ExploreXShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ExploreXTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val glassTokens = if (darkTheme) DarkGlassTokens else LightGlassTokens

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalGlassTokens provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ExploreXTypography,
            shapes = ExploreXShapes,
            content = content
        )
    }
}
