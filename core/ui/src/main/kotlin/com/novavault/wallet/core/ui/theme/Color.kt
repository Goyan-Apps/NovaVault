package com.novavault.wallet.core.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * NovaVault palette. Deep navy surfaces with azure/violet accents; mint marks
 * verified blockchain data, amber marks simulated demo data.
 */
object NovaColors {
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

    // Light theme
    val LightBackground = Color(0xFFF6F8FC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFEDF1F9)
    val LightPrimary = Color(0xFF2750C8)
    val LightSecondary = Color(0xFF6D28D9)
    val LightTertiary = Color(0xFF0E9F6E)
    val LightTextPrimary = Color(0xFF0B1220)
    val LightTextSecondary = Color(0xFF4A5875)
    val LightOutline = Color(0xFFD8DFEC)

    // Data source tints (identical semantics in both themes)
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
