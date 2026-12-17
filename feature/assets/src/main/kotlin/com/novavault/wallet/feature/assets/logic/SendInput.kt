package com.novavault.wallet.feature.assets.logic

import java.math.BigDecimal

sealed interface AmountValidation {
    data object Ok : AmountValidation
    data object Empty : AmountValidation
    data object NotANumber : AmountValidation
    data object NotPositive : AmountValidation
    data object ExceedsBalance : AmountValidation
}

/** Pure send-form validation (send itself is disabled in v1 for safety). */
object SendInput {

    fun validateAmount(raw: String, available: BigDecimal?): AmountValidation {
        val text = raw.trim()
        if (text.isEmpty()) return AmountValidation.Empty
        val value = runCatching { BigDecimal(text) }.getOrNull() ?: return AmountValidation.NotANumber
        if (value <= BigDecimal.ZERO) return AmountValidation.NotPositive
        if (available != null && value > available) return AmountValidation.ExceedsBalance
        return AmountValidation.Ok
    }

    fun validateAddress(address: String, validator: (String) -> Boolean): Boolean =
        address.isNotBlank() && validator(address.trim())
}
