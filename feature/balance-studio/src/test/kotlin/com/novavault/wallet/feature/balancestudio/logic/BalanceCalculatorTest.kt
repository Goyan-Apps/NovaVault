package com.novavault.wallet.feature.balancestudio.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class BalanceCalculatorTest {

    @Test
    fun totalsMultiplyAmountByPrice() {
        val total = BalanceCalculator.total(
            listOf(
                BigDecimal("100") to BigDecimal("1.50"),
                BigDecimal("2") to BigDecimal("25"),
            ),
        )
        assertEquals(0, BigDecimal("200.00").compareTo(total))
    }

    @Test
    fun missingAmountOrPriceCountsAsZero() {
        val total = BalanceCalculator.total(
            listOf(
                null to BigDecimal("5"),
                BigDecimal("10") to null,
                BigDecimal("3") to BigDecimal("2"),
            ),
        )
        assertEquals(0, BigDecimal("6").compareTo(total))
    }

    @Test
    fun emptyPortfolioIsZero() {
        assertEquals(0, BigDecimal.ZERO.compareTo(BalanceCalculator.total(emptyList())))
    }

    @Test
    fun parseAmount() {
        assertEquals(0, BigDecimal("1.5").compareTo(BalanceCalculator.parseAmount("1.5")!!))
        assertEquals(0, BigDecimal("1000").compareTo(BalanceCalculator.parseAmount(" 1000 ")!!))
        assertNull(BalanceCalculator.parseAmount("abc"))
        assertNull(BalanceCalculator.parseAmount(""))
        assertNull(BalanceCalculator.parseAmount(null))
        assertTrue(BalanceCalculator.isValidAmount("0.000001"))
        assertFalse(BalanceCalculator.isValidAmount("1,5"))
    }
}
