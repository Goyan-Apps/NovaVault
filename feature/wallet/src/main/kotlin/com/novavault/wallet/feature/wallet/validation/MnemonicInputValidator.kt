package com.novavault.wallet.feature.wallet.validation

/** Normalises free-typed recovery phrases before validation. */
object MnemonicInputValidator {

    fun split(raw: String): List<String> =
        raw.trim().lowercase()
            .split(Regex("[\\s,;]+"))
            .filter { it.isNotEmpty() }

    fun normalize(raw: String): String = split(raw).joinToString(" ")

    fun wordCount(raw: String): Int = split(raw).size
}
