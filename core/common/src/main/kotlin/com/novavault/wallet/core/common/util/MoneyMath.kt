package com.novavault.wallet.core.common.util

import java.math.BigDecimal

/** Portfolio arithmetic shared by Home and Balance Studio. */
object MoneyMath {

    /** Sum of amount * unit price for each entry. */
    fun portfolioTotal(entries: List<Pair<BigDecimal, BigDecimal>>): BigDecimal =
        entries.fold(BigDecimal.ZERO) { acc, (amount, price) -> acc + amount.multiply(price) }

    fun sum(values: List<BigDecimal>): BigDecimal = values.fold(BigDecimal.ZERO) { acc, v -> acc + v }
}
