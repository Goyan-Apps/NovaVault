package com.novavault.wallet.feature.wallet.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MnemonicInputValidatorTest {

    @Test
    fun splitsOnAnyWhitespace() {
        assertEquals(
            listOf("abandon", "ability", "able"),
            MnemonicInputValidator.split("abandon  ability\table\n"),
        )
    }

    @Test
    fun splitsOnCommonSeparators() {
        assertEquals(
            listOf("abandon", "ability", "able"),
            MnemonicInputValidator.split("abandon, ability;able"),
        )
    }

    @Test
    fun lowercasesAndTrims() {
        assertEquals("abandon ability", MnemonicInputValidator.normalize("  ABANDON  Ability  "))
    }

    @Test
    fun wordCounts() {
        assertEquals(12, MnemonicInputValidator.wordCount("w ".repeat(12)))
        assertEquals(0, MnemonicInputValidator.wordCount("   "))
        assertTrue(MnemonicInputValidator.split("").isEmpty())
    }
}
