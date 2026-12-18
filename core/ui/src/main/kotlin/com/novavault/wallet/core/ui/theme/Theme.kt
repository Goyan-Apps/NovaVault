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
    primary = Color(0xFF5B67FF),
    onPrimary = Color.White,
    primaryContainer = NovaColors.TrustBlueDark,
    onPrimaryContainer = Color(0xFFE6E9FF),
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
    error = Color(0xFFFF5A5E),
    onError = Color(0xFF2B0A0A),
    scrim = Color(0xCC05070D),
)

private val LightScheme = lightColorScheme(
    primary = NovaColors.TrustBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E6FF),
    onPrimaryContainer = Color(0xFF0B1145),
    secondary = Color(0xFF0B111E),
    onSecondary = Color.White,
    secondaryContainer = NovaColors.Gray100,
    onSecondaryContainer = Color(0xFF0B111E),
    tertiary = NovaColors.TrustGreen,
    onTertiary = Color.White,
    background = NovaColors.LightBackground,
    onBackground = NovaColors.LightTextPrimary,
    surface = NovaColors.LightSurface,
    onSurface = NovaColors.LightTextPrimary,
    surfaceVariant = NovaColors.Gray100,
    onSurfaceVariant = NovaColors.GrayTextSecondary,
    surfaceContainer = NovaColors.Gray100,
    surfaceContainerHigh = NovaColors.Gray150,
    surfaceContainerHighest = NovaColors.Gray200,
    outline = NovaColors.Gray200,
    outlineVariant = Color(0xFFF0F2F6),
    error = NovaColors.TrustRed,
    onError = Color.White,
    scrim = Color(0x990B1220),
)

val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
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
