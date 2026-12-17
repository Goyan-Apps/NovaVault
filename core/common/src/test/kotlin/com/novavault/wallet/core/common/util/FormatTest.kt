package com.novavault.wallet.core.common.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class FormatTest {

    @Test
    fun `sun to trx conversion`() {
        assertEquals(BigDecimal("1.000000"), Format.sunToTrx(1_000_000L))
        assertEquals(BigDecimal("0.000001"), Format.sunToTrx(1L))
        assertEquals(BigDecimal("1234.567891"), Format.sunToTrx(1234567891L))
    }

    @Test
    fun `amount formatting trims trailing zeros and adds separators`() {
        assertEquals("1", Format.amount(BigDecimal("1.00000000")))
        assertEquals("12,500.5", Format.amount(BigDecimal("12500.50")))
        assertEquals("0.000001", Format.amount(BigDecimal("0.000001")))
        assertEquals("1,234,567.89", Format.amount(BigDecimal("1234567.89")))
    }

    @Test
    fun `usd formatting`() {
        assertEquals("$1,234.56", Format.usd(BigDecimal("1234.5644")))
        assertEquals("$0.01", Format.usd(BigDecimal("0.006")))
        assertEquals("$0.00", Format.usd(BigDecimal("0.001")))
    }

    @Test
    fun `short address keeps prefix and suffix`() {
        val a = "TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga"
        assertEquals("TKAaLk...14CLga", Format.shortAddress(a))
        assertEquals("ab", Format.shortAddress("ab"))
    }

    @Test
    fun `relative time buckets`() {
        val now = 1_700_000_000_000L
        assertEquals("just now", Format.relativeTime(now - 5_000, now))
        assertEquals("2m ago", Format.relativeTime(now - 120_000, now))
        assertEquals("3h ago", Format.relativeTime(now - 3 * 3_600_000, now))
        assertEquals("2d ago", Format.relativeTime(now - 2 * 86_400_000, now))
    }

    @Test
    fun `hex round trip`() {
        val bytes = byteArrayOf(0x41, 0x10, 0x7f.toByte(), 0x00)
        assertEquals("41107f00", Format.bytesToHex(bytes))
        assertEquals("41107f00", Format.bytesToHex(Format.hexToBytes("0x41107f00")!!))
        assertEquals(null, Format.hexToBytes("abc"))
    }
}
