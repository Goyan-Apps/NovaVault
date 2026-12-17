package com.novavault.wallet.feature.assets.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class SendInputTest {

    @Test
    fun emptyAmountIsRejected() {
        assertEquals(AmountValidation.Empty, SendInput.validateAmount("", BigDecimal.TEN))
        assertEquals(AmountValidation.Empty, SendInput.validateAmount("   ", BigDecimal.TEN))
    }

    @Test
    fun nonNumericIsRejected() {
        assertEquals(AmountValidation.NotANumber, SendInput.validateAmount("12abc", BigDecimal.TEN))
    }

    @Test
    fun zeroAndNegativeAreRejected() {
        assertEquals(AmountValidation.NotPositive, SendInput.validateAmount("0", BigDecimal.TEN))
        assertEquals(AmountValidation.NotPositive, SendInput.validateAmount("-3", BigDecimal.TEN))
    }

    @Test
    fun exceedingBalanceIsRejected() {
        assertEquals(AmountValidation.ExceedsBalance, SendInput.validateAmount("11", BigDecimal("10")))
    }

    @Test
    fun validAmountPasses() {
        assertEquals(AmountValidation.Ok, SendInput.validateAmount("9.5", BigDecimal("10")))
        assertEquals(AmountValidation.Ok, SendInput.validateAmount("10", BigDecimal("10")))
    }

    @Test
    fun nullBalanceSkipsBalanceCheck() {
        assertEquals(AmountValidation.Ok, SendInput.validateAmount("999999", null))
    }

    @Test
    fun addressMustPassValidator() {
        val validTron = { a: String -> a.startsWith("T") && a.length == 34 }
        assertTrue(SendInput.validateAddress("TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga", validTron))
        assertEquals(false, SendInput.validateAddress("not-an-address", validTron))
        assertEquals(false, SendInput.validateAddress("", validTron))
    }
}
