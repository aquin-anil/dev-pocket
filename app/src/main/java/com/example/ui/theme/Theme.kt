package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.prefs.AccentColorOption
import com.example.core.prefs.ThemeMode

private val DevPocketShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DevPocketTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentColor: AccentColorOption = AccentColorOption.CYAN,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val primary = Color(accentColor.hex)
    val secondary = if (accentColor == AccentColorOption.BLUE) Color(0xFF06B6D4) else InfoBlue

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF031018),
            primaryContainer = primary.copy(alpha = 0.18f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondary.copy(alpha = 0.18f),
            onSecondaryContainer = Color(0xFFBAE6FD),
            tertiary = SuccessGreen,
            background = NavyObsidian,
            onBackground = TextPrimaryDark,
            surface = NavySurface,
            onSurface = TextPrimaryDark,
            surfaceVariant = NavySurfaceVariant,
            onSurfaceVariant = TextSecondaryDark,
            outline = NavyBorder,
            outlineVariant = NavyBorder.copy(alpha = 0.6f),
            error = ErrorRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF0C4A6E),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondary.copy(alpha = 0.14f),
            onSecondaryContainer = Color(0xFF1E3A8A),
            tertiary = SuccessGreen,
            background = LightBackground,
            onBackground = TextPrimaryLight,
            surface = LightSurface,
            onSurface = TextPrimaryLight,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = TextSecondaryLight,
            outline = LightBorder,
            outlineVariant = LightBorder.copy(alpha = 0.7f),
            error = ErrorRed,
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = DevPocketShapes,
        content = content
    )
}
