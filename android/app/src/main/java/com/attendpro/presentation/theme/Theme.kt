package com.attendpro.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.attendpro.domain.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = IndigoLight,
    onPrimary = DeepNavy,
    primaryContainer = IndigoPrimary,
    onPrimaryContainer = WhiteText,
    secondary = PurpleGlow,
    onSecondary = DeepNavy,
    secondaryContainer = PurpleAccent,
    onSecondaryContainer = WhiteText,
    tertiary = CyanBeam,
    background = DeepNavy,
    onBackground = WhiteText,
    surface = NavySurface,
    onSurface = WhiteText,
    surfaceVariant = NavyCard,
    onSurfaceVariant = SoftSlateText,
    outline = NavyBorder,
    error = ErrorRed,
    onError = WhiteText,
    errorContainer = ErrorRedContainer,
    onErrorContainer = WhiteText
)

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = WhiteText,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = DeepNavy,
    secondary = PurpleAccent,
    onSecondary = WhiteText,
    secondaryContainer = Color(0xFFF3E8FF),
    onSecondaryContainer = DeepNavy,
    tertiary = PendingBlue,
    background = LightBackground,
    onBackground = DarkNeutralText,
    surface = LightSurface,
    onSurface = DarkNeutralText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = MutedNeutralText,
    outline = Color(0xFFCBD5E1),
    error = ErrorRed,
    onError = WhiteText,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun AttendProTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
        typography = AttendProTypography,
        content = content
    )
}
