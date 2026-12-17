package com.novavault.wallet.core.common.settings

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class LanguageOption { SYSTEM, ENGLISH }

data class TronEndpoint(
    val id: String,
    val label: String,
    val baseUrl: String,
) {
    val isTestnetPreset: Boolean get() = id in listOf(NILE_ID, SHASTA_ID)

    companion object {
        const val NILE_ID = "nile"
        const val SHASTA_ID = "shasta"
        const val CUSTOM_ID = "custom"
        val NILE = TronEndpoint(NILE_ID, "Nile Testnet", "https://nile.trongrid.io")
        val SHASTA = TronEndpoint(SHASTA_ID, "Shasta Testnet", "https://api.shasta.trongrid.io")
        val presets = listOf(NILE, SHASTA)
        fun byId(id: String): TronEndpoint? = presets.firstOrNull { it.id == id }
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: LanguageOption = LanguageOption.SYSTEM,
    val hideBalances: Boolean = false,
    val endpointId: String = TronEndpoint.NILE_ID,
    val customEndpointUrl: String? = null,
    val iconAliasKey: String = "default",
    val activeWalletId: Long? = null,
)

/**
 * Endpoint guard rails. v1.0 is testnet-only: known mainnet hosts are rejected
 * outright, custom hosts require an explicit acknowledgement flag.
 */
object EndpointPolicy {
    const val MAINNET_TRONGRID_HOST = "api.trongrid.io"

    fun isHttps(url: String): Boolean = url.startsWith("https://")

    fun isKnownMainnet(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host }.getOrNull()?.lowercase() ?: return false
        return host == MAINNET_TRONGRID_HOST
    }

    fun looksValid(url: String): Boolean = isHttps(url) &&
        runCatching { java.net.URI(url) }.isSuccess &&
        runCatching { java.net.URI(url).host }.getOrNull() != null

    fun normalize(url: String): String = url.trim().trimEnd('/')
}
