package com.novavault.wallet.core.common.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class MoneyMathTest {

    @Test
    fun `portfolio total multiplies and sums`() {
        val entries = listOf(
            BigDecimal("100.5") to BigDecimal("2"),
            BigDecimal("0.25") to BigDecimal("10"),
        )
        assertEquals(0, BigDecimal("203.50").compareTo(MoneyMath.portfolioTotal(entries)))
    }

    @Test
    fun `empty portfolio is zero`() {
        assertEquals(0, BigDecimal.ZERO.compareTo(MoneyMath.portfolioTotal(emptyList())))
    }

    @Test
    fun `entries without price contribute nothing`() {
        val entries = listOf(BigDecimal("5") to BigDecimal.ZERO)
        assertEquals(0, BigDecimal.ZERO.compareTo(MoneyMath.portfolioTotal(entries)))
    }
}
