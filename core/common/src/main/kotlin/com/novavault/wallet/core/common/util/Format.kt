package com.novavault.wallet.core.common.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** Presentation formatting. Pure and unit tested; never invents data. */
object Format {

    private val SUN = BigDecimal(1_000_000L)

    fun sunToTrx(sun: Long): BigDecimal = BigDecimal(sun).divide(SUN, 6, RoundingMode.HALF_DOWN)

    fun sunToTrx(sun: String): BigDecimal? = sun.toLongOrNull()?.let { sunToTrx(it) }

    /** Compact amount with up to [maxFrac] fraction digits and thousands separators. */
    fun amount(value: BigDecimal, maxFrac: Int = 8): String {
        val trimmed = value.stripTrailingZeros()
        val scaled = if (trimmed.scale() < 0) trimmed.setScale(0) else trimmed
        val capped = scaled.setScale(minOf(scaled.scale(), maxFrac), RoundingMode.HALF_DOWN)
        val str = capped.stripTrailingZeros().toPlainString()
        val parts = str.split(".")
        val intPart = parts[0].mapIndexed { i, c -> listOf(c, ',').takeIf { (parts[0].length - 1 - i) % 3 == 0 && i != parts[0].length - 1 }?.joinToString("") ?: c.toString() }.joinToString("")
        return if (parts.size == 1) intPart else "$intPart.${parts[1]}"
    }

    /** USD formatting, always exactly 2 fraction digits. */
    fun usd(value: BigDecimal): String {
        val v = value.setScale(2, RoundingMode.HALF_DOWN)
        val df = java.text.DecimalFormat("#,##0.00", java.text.DecimalFormatSymbols(Locale.US))
        return "$" + df.format(v)
    }

    /** USD unit price: 2 decimals for $1+, trailing-zero-trimmed for micro prices. */
    fun price(value: Double): String {
        return if (value >= 1.0) {
            "$" + String.format(Locale.US, "%,.2f", value)
        } else {
            "$" + java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
        }
    }

    fun shortAddress(address: String, lead: Int = 6, tail: Int = 6): String =
        if (address.length <= lead + tail + 3) address
        else "${address.take(lead)}...${address.takeLast(tail)}"

    /** Compact holder counts: 1_234 -> "1.2K", 5_600_000 -> "5.6M". */
    fun compactNumber(value: Long): String = when {
        value >= 1_000_000 -> {
            val m = value / 100_000.0
            if (m >= 10) "${(m / 10).toInt()}M" else "${"%.1f".format(Locale.US, m)}M"
        }
        value >= 1_000 -> {
            val k = value / 100.0
            if (k >= 10) "${(k / 10).toInt()}K" else "${"%.1f".format(Locale.US, k)}K"
        }
        else -> value.toString()
    }

    fun relativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diff = (nowMs - timestampMs).coerceAtLeast(0)
        val s = diff / 1000
        return when {
            s < 60 -> "just now"
            s < 3600 -> "${s / 60}m ago"
            s < 86_400 -> "${s / 3600}h ago"
            s < 86_400 * 30 -> "${s / 86_400}d ago"
            else -> "${s / (86_400 * 30)}mo ago"
        }
    }

    fun hexToBytes(hex: String): ByteArray? {
        val h = hex.removePrefix("0x")
        if (h.isEmpty() || h.length % 2 != 0) return null
        return try {
            ByteArray(h.length / 2) { i ->
                ((Character.digit(h[i * 2], 16) shl 4) + Character.digit(h[i * 2 + 1], 16)).toByte()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun bytesToHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(Locale.US, it) }
}
