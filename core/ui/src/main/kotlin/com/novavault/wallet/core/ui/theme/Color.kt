package com.novavault.wallet.core.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * NovaVault palette. Trust-style light surfaces with a vivid blue accent;
 * green marks positive/verified data, amber marks simulated demo data.
 */
object NovaColors {

    // ---- Trust-style brand palette (light theme primary look) ----
    val TrustBlue = Color(0xFF3B49FF)
    val TrustBlueDark = Color(0xFF2F3BD6)
    val TrustGreen = Color(0xFF17A45C)
    val TrustRed = Color(0xFFE0383C)
    val Gray100 = Color(0xFFF3F5F9)
    val Gray150 = Color(0xFFF0F2F6)
    val Gray200 = Color(0xFFE9ECF2)
    val GrayTextSecondary = Color(0xFF71778F)
    // Dark surfaces
    val Navy900 = Color(0xFF0A0F1E)
    val Navy850 = Color(0xFF0D1526)
    val Navy800 = Color(0xFF101828)
    val Navy700 = Color(0xFF182238)
    val Navy600 = Color(0xFF1F2C47)

    // Accents
    val Azure300 = Color(0xFF8FB2FF)
    val Azure400 = Color(0xFF5B8CFF)
    val Azure500 = Color(0xFF3D6FE8)
    val Azure600 = Color(0xFF2B54C0)
    val Violet400 = Color(0xFF8B5CF6)
    val Violet500 = Color(0xFF7C4DE0)
    val Mint400 = Color(0xFF22D3A7)
    val Mint500 = Color(0xFF14B98B)
    val Amber400 = Color(0xFFF5B942)
    val Amber500 = Color(0xFFD9A02B)
    val Red400 = Color(0xFFFF6B6B)

    // Text on dark
    val TextPrimaryDark = Color(0xFFF2F6FF)
    val TextSecondaryDark = Color(0xFF9AA7C7)
    val TextTertiaryDark = Color(0xFF66748F)
    val OutlineDark = Color(0xFF263248)

    // Light theme (Trust-style: white background, soft gray containers)
    val LightBackground = Color(0xFFFFFFFF)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFF3F5F9)
    val LightPrimary = TrustBlue
    val LightSecondary = Color(0xFF0B111E)
    val LightTertiary = TrustGreen
    val LightTextPrimary = Color(0xFF0B111E)
    val LightTextSecondary = Color(0xFF71778F)
    val LightOutline = Color(0xFFE9ECF2)

    // Data source tints (identical semantics in both themes)
    val SimulatedOrange = Color(0xFFFF8A00)
    val VerifiedTint = Color(0xFF22D3A7)
    val DemoTint = Color(0xFFF5B942)
    val UnavailableTint = Color(0xFF8A97B2)
}

/** Deterministic gradient pair for token avatars, derived from the symbol. */
data class GradientPair(val start: Color, val end: Color)

private val AVATAR_GRADIENTS = listOf(
    GradientPair(Color(0xFF2B5BE3), Color(0xFF7A4FF0)),
    GradientPair(Color(0xFF0E9F6E), Color(0xFF22D3A7)),
    GradientPair(Color(0xFFC026D3), Color(0xFF7C3AED)),
    GradientPair(Color(0xFFD97706), Color(0xFFF5B942)),
    GradientPair(Color(0xFF0891B2), Color(0xFF38BDF8)),
    GradientPair(Color(0xFFDC2626), Color(0xFFF97316)),
    GradientPair(Color(0xFF4338CA), Color(0xFF38BDF8)),
    GradientPair(Color(0xFF059669), Color(0xFF4ADE80)),
    GradientPair(Color(0xFF9F1239), Color(0xFFF43F5E)),
    GradientPair(Color(0xFF166534), Color(0xFF84CC16)),
)

fun tokenGradient(symbol: String): GradientPair {
    val h = symbol.uppercase().fold(0) { acc, c -> (acc * 31 + c.code) and 0x7FFFFFFF }
    return AVATAR_GRADIENTS[h % AVATAR_GRADIENTS.size]
}
