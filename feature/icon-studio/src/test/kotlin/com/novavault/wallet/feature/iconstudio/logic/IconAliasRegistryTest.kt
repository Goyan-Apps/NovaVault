package com.novavault.wallet.feature.iconstudio.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IconAliasRegistryTest {

    @Test
    fun keysAndComponentNamesAreUnique() {
        assertTrue(IconAliasRegistry.isUnique())
    }

    @Test
    fun defaultPointsAtMainActivity() {
        val def = IconAliasRegistry.optionFor(IconAliasRegistry.DEFAULT_KEY)!!
        assertEquals(".MainActivity", def.componentName)
    }

    @Test
    fun aliasesExcludeMainActivity() {
        assertTrue(IconAliasRegistry.aliases.isNotEmpty())
        assertTrue(IconAliasRegistry.aliases.none { it.componentName == ".MainActivity" })
        assertTrue(IconAliasRegistry.aliases.all { it.componentName.startsWith(".Launcher") })
    }

    @Test
    fun lookupUnknownKeyReturnsNull() {
        assertNull(IconAliasRegistry.optionFor("nope"))
        assertNull(IconAliasRegistry.componentClass("nope"))
    }

    @Test
    fun inspiredVariantIsClearlyLabelled() {
        val novaShield = IconAliasRegistry.options.first { it.key == "nova_shield" }
        assertTrue(novaShield.label.contains("original", ignoreCase = true) || novaShield.description.contains("original", true))
    }

    @Test
    fun requiredThemesExist() {
        val keys = IconAliasRegistry.options.map { it.key }
        assertTrue(keys.containsAll(listOf("light", "blue", "purple", "gold", "minimal", "nova_shield", "onyx", "default")))
    }

    @Test
    fun userSuppliedShieldOptionExists() {
        val trust = IconAliasRegistry.optionFor("trust_shield")!!
        assertEquals(".LauncherTrust", trust.componentName)
        assertTrue(IconAliasRegistry.aliases.any { it.key == "trust_shield" })
    }
}
