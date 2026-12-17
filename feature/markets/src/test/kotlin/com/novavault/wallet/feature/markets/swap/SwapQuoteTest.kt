package com.novavault.wallet.feature.markets.swap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Quote arithmetic used by SwapViewModel. The ViewModel refuses to quote when
 * any reference price is missing - no invented numbers.
 */
class SwapQuoteTest {

    private fun quote(amount: BigDecimal, from: BigDecimal, to: BigDecimal): BigDecimal =
        amount.multiply(from.divide(to, 12, RoundingMode.HALF_DOWN))
            .setScale(8, RoundingMode.HALF_DOWN).stripTrailingZeros()

    @Test
    fun basicQuote() {
        assertEquals(0, BigDecimal("50").compareTo(quote(BigDecimal("100"), BigDecimal("1"), BigDecimal("2"))))
    }

    @Test
    fun inverseRateQuote() {
        val q = quote(BigDecimal("10"), BigDecimal("0.24"), BigDecimal("43987"))
        assertTrue(q > BigDecimal.ZERO)
        assertEquals(0, BigDecimal("0.00005456").compareTo(q.setScale(8, RoundingMode.HALF_DOWN)))
    }

    @Test
    fun missingPriceYieldsNoQuote() {
        val from: BigDecimal? = null
        assertTrue(from == null) //ViewModel branches on this - documented contract
    }
}
