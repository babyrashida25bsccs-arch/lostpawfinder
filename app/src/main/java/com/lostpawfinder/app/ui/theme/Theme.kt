package com.lostpawfinder.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = ForestLight,
    onPrimaryContainer = BrownText,
    secondary = OrangePrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9BC),
    onSecondaryContainer = BrownText,
    tertiary = OrangeDark,
    background = CreamBackground,
    onBackground = BrownText,
    surface = WarmWhite,
    onSurface = BrownText,
    surfaceVariant = Color(0xFFF6EADD),
    onSurfaceVariant = Color(0xFF6B5547),
    outline = WarmBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColors = darkColorScheme(
    primary = DarkOrange,
    onPrimary = Color(0xFF3B1A06),
    primaryContainer = Color(0xFF5C2D11),
    onPrimaryContainer = Color(0xFFFFE4CE),
    secondary = Color(0xFFFFC49B),
    onSecondary = Color(0xFF3B1A06),
    secondaryContainer = Color(0xFF4E2710),
    onSecondaryContainer = Color(0xFFFFE4CE),
    tertiary = Color(0xFF9BD8B6),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFD7C2B2),
    outline = DarkBorder,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun LostPawFinderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colors,
        typography = LostPawTypography,
        content = content
    )
}
