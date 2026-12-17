package com.novavault.wallet.feature.balancestudio.logic

import java.math.BigDecimal

/** Pure arithmetic for staged demo portfolios. */
object BalanceCalculator {

    fun total(amounts: List<Pair<BigDecimal?, BigDecimal?>>): BigDecimal =
        amounts.fold(BigDecimal.ZERO) { acc, (amount, price) ->
            acc + (amount ?: BigDecimal.ZERO).multiply(price ?: BigDecimal.ZERO)
        }

    fun parseAmount(text: String?): BigDecimal? {
        val t = text?.trim() ?: return null
        if (t.isEmpty()) return null
        return runCatching { BigDecimal(t) }.getOrNull()
    }

    fun isValidAmount(text: String?): Boolean = parseAmount(text) != null
}
