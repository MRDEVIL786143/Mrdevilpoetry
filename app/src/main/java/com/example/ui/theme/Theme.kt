package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.AppThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = SoftGold,
    onPrimary = ObsidianBlack,
    primaryContainer = CrimsonMuted,
    onPrimaryContainer = PaleGold,
    secondary = CrimsonPrimary,
    onSecondary = IvoryInk,
    secondaryContainer = CharcoalHighest,
    onSecondaryContainer = IvoryInk,
    tertiary = PaleGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IvoryInk,
    surface = CharcoalBase,
    onSurface = IvoryInk,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = MutedAsh,
    outline = SubtleDividerDark,
    outlineVariant = Color(0xFF3A3528),
    error = Color(0xFFEF5350),
    onError = Color.Black
)

private val AmoledColorScheme = darkColorScheme(
    primary = SoftGold,
    onPrimary = PureAmoledBlack,
    primaryContainer = CrimsonMuted,
    onPrimaryContainer = PaleGold,
    secondary = CrimsonPrimary,
    onSecondary = IvoryInk,
    secondaryContainer = Color(0xFF141418),
    onSecondaryContainer = IvoryInk,
    tertiary = PaleGold,
    onTertiary = PureAmoledBlack,
    background = PureAmoledBlack,
    onBackground = IvoryInk,
    surface = PureAmoledBlack,
    onSurface = IvoryInk,
    surfaceVariant = Color(0xFF111115),
    onSurfaceVariant = MutedAsh,
    outline = Color(0xFF222026),
    outlineVariant = Color(0xFF332D22),
    error = Color(0xFFEF5350),
    onError = Color.Black
)

private val LightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6E3E6),
    onPrimaryContainer = CrimsonMuted,
    secondary = DeepGold,
    onSecondary = Color.White,
    secondaryContainer = ParchmentElevated,
    onSecondaryContainer = EspressoInk,
    tertiary = SoftGold,
    onTertiary = EspressoInk,
    background = ParchmentBg,
    onBackground = EspressoInk,
    surface = ParchmentSurface,
    onSurface = EspressoInk,
    surfaceVariant = ParchmentElevated,
    onSurfaceVariant = WarmStone,
    outline = SubtleDividerLight,
    outlineVariant = Color(0xFFC9BCA6),
    error = Color(0xFFB00020),
    onError = Color.White
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MRDevilPoetryTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK -> DarkColorScheme
        AppThemeMode.AMOLED -> AmoledColorScheme
        AppThemeMode.LIGHT -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = themeMode == AppThemeMode.LIGHT
                    isAppearanceLightNavigationBars = themeMode == AppThemeMode.LIGHT
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
