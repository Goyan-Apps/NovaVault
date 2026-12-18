package com.novavault.wallet.core.common.settings

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class LanguageOption { SYSTEM, ENGLISH }

/** Classifies a TRON network by trust level. Mainnet is strictly read-only in NovaVault. */
enum class NetworkKind(val label: String) {
    MAINNET("Mainnet"),
    TESTNET("Testnet"),
}

/**
 * A TRON network NovaVault can talk to.
 *
 * v2.0 ships three presets: TRON Mainnet (READ ONLY), Nile Testnet and Shasta
 * Testnet. Every preset has its own endpoint, its own data source and its own
 * caches; balances, tokens and history are never mixed between networks.
 *
 * [readOnly] is enforced at the network layer: when the active network is
 * mainnet, only read endpoints can be called and transfer/signing features are
 * disabled across the UI.
 */
data class TronNetwork(
    val id: String,
    val label: String,
    val baseUrl: String,
    val kind: NetworkKind,
    val readOnly: Boolean,
    val description: String,
) {
    val isMainnet: Boolean get() = kind == NetworkKind.MAINNET
    val isTestnetPreset: Boolean get() = kind == NetworkKind.TESTNET

    companion object {
        const val MAINNET_ID = "mainnet"
        const val NILE_ID = "nile"
        const val SHASTA_ID = "shasta"
        const val CUSTOM_ID = "custom"

        val MAINNET = TronNetwork(
            id = MAINNET_ID,
            label = "TRON Mainnet",
            baseUrl = "https://api.trongrid.io",
            kind = NetworkKind.MAINNET,
            readOnly = true,
            description = "Live mainnet data. READ ONLY: no transfers, signing or broadcasting.",
        )
        val NILE = TronNetwork(
            id = NILE_ID,
            label = "Nile Testnet",
            baseUrl = "https://nile.trongrid.io",
            kind = NetworkKind.TESTNET,
            readOnly = false,
            description = "Public TRON testnet for development and demos.",
        )
        val SHASTA = TronNetwork(
            id = SHASTA_ID,
            label = "Shasta Testnet",
            baseUrl = "https://api.shasta.trongrid.io",
            kind = NetworkKind.TESTNET,
            readOnly = false,
            description = "Public TRON testnet for development and demos.",
        )

        /** Display order: mainnet first so the read-only nature is obvious. */
        val presets = listOf(MAINNET, NILE, SHASTA)

        fun byId(id: String): TronNetwork? = presets.firstOrNull { it.id == id }
    }
}

/** Back-compat alias used across feature modules. */
typealias TronEndpoint = TronNetwork

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: LanguageOption = LanguageOption.SYSTEM,
    val hideBalances: Boolean = false,
    val networkId: String = TronNetwork.NILE_ID,
    val customEndpointUrl: String? = null,
    val iconAliasKey: String = "default",
    val activeWalletId: Long? = null,
    /**
     * Optional user-defined branding name shown in the app (Settings). Null or
     * blank keeps the default NovaVault branding. The Android launcher label is
     * not changed at runtime - Android cannot rename an installed app safely.
     */
    val appName: String? = null,
    /** Active chain for the dashboard (a [Chain.id]); default TRON. */
    val activeChain: String = "tron",
    /**
     * Watch-only public addresses per chain, entered by the user in network
     * settings. Public addresses ONLY - no key material is ever requested or
     * stored for these chains.
     */
    val watchAddresses: Map<String, String> = emptyMap(),
)

/**
 * Endpoint guard rails. Custom endpoints stay testnet-only: users who want
 * mainnet data must use the audited, read-only MAINNET preset. Mainnet hosts
 * can never be configured through the custom field.
 */
object EndpointPolicy {
    const val MAINNET_TRONGRID_HOST = "api.trongrid.io"

    fun isHttps(url: String): Boolean = url.startsWith("https://")

    fun isKnownMainnet(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host }.getOrNull()?.lowercase() ?: return false
        return host == MAINNET_TRONGRID_HOST || host.endsWith(".trongrid.io") && !isTestnetTrongridHost(host)
    }

    private fun isTestnetTrongridHost(host: String): Boolean =
        host.startsWith("nile.") || host.startsWith("api.shasta.") || host.startsWith("shasta.")

    fun looksValid(url: String): Boolean = isHttps(url) &&
        runCatching { java.net.URI(url) }.isSuccess &&
        runCatching { java.net.URI(url).host }.getOrNull() != null

    fun normalize(url: String): String = url.trim().trimEnd('/')
}
