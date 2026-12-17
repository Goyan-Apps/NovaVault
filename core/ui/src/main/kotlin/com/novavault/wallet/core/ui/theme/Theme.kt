package com.novavault.wallet.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.novavault.wallet.core.common.settings.ThemeMode

private val DarkScheme = darkColorScheme(
    primary = NovaColors.Azure400,
    onPrimary = Color.White,
    primaryContainer = NovaColors.Azure600,
    onPrimaryContainer = Color(0xFFE6EEFF),
    secondary = NovaColors.Violet400,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3A2B63),
    onSecondaryContainer = Color(0xFFEADDFF),
    tertiary = NovaColors.Mint400,
    onTertiary = Color(0xFF00291D),
    background = NovaColors.Navy900,
    onBackground = NovaColors.TextPrimaryDark,
    surface = NovaColors.Navy850,
    onSurface = NovaColors.TextPrimaryDark,
    surfaceVariant = NovaColors.Navy700,
    onSurfaceVariant = NovaColors.TextSecondaryDark,
    surfaceContainer = NovaColors.Navy800,
    surfaceContainerHigh = NovaColors.Navy700,
    surfaceContainerHighest = NovaColors.Navy600,
    outline = NovaColors.OutlineDark,
    outlineVariant = Color(0xFF1D2940),
    error = NovaColors.Red400,
    onError = Color(0xFF2B0A0A),
    scrim = Color(0xCC05070D),
)

private val LightScheme = lightColorScheme(
    primary = NovaColors.LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE6FF),
    onPrimaryContainer = Color(0xFF0B1E55),
    secondary = NovaColors.LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEADDFF),
    onSecondaryContainer = Color(0xFF2E0F5C),
    tertiary = NovaColors.LightTertiary,
    onTertiary = Color.White,
    background = NovaColors.LightBackground,
    onBackground = NovaColors.LightTextPrimary,
    surface = NovaColors.LightSurface,
    onSurface = NovaColors.LightTextPrimary,
    surfaceVariant = NovaColors.LightSurfaceVariant,
    onSurfaceVariant = NovaColors.LightTextSecondary,
    surfaceContainer = NovaColors.LightSurface,
    surfaceContainerHigh = NovaColors.LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE2E8F3),
    outline = NovaColors.LightOutline,
    outlineVariant = Color(0xFFE5EAF3),
    error = Color(0xFFB3261E),
    onError = Color.White,
    scrim = Color(0x990B1220),
)

val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NovaVaultTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content,
    )
}

/** Convenience for data-source tinting that matches the current theme. */
@Composable
fun dataSourceColor(source: com.novavault.wallet.core.common.model.DataSource): Color {
    val dark = MaterialTheme.colorScheme.background == NovaColors.Navy900
    return when (source) {
        com.novavault.wallet.core.common.model.DataSource.VERIFIED -> NovaColors.VerifiedTint
        com.novavault.wallet.core.common.model.DataSource.SIMULATED -> NovaColors.DemoTint
        com.novavault.wallet.core.common.model.DataSource.UNAVAILABLE -> NovaColors.UnavailableTint
    }.let { if (dark) it else it } // tints are readable on both themes by design
}
