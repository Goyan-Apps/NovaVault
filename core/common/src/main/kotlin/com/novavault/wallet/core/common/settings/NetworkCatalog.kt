package com.novavault.wallet.core.common.settings

import com.novavault.wallet.core.common.model.Chain

/**
 * One connected blockchain network NovaVault can talk to read-only. Each entry
 * is backed by a real [com.novavault.wallet.core.blockchain.ChainAdapter]; a
 * network is listed here only after its adapter passed live connectivity and
 * data-retrieval verification.
 */
data class ConnectedNetwork(
    val chain: Chain,
    /** Unique network id, e.g. "ethereum-mainnet". */
    val networkId: String,
    val displayName: String,
    val nativeSymbol: String,
    /** EVM chain id in hex ("0x1"); null for non-EVM chains. */
    val chainIdHex: String?,
    /** Primary public RPC/API endpoint (HTTPS only). */
    val rpcUrl: String,
    /** Optional fallback endpoint used when the primary fails. */
    val fallbackRpcUrl: String?,
    val isMainnet: Boolean,
    /**
     * True when the network can never move funds in NovaVault. All Phase 1+
     * non-TRON networks are strictly watch-only; TRON follows its own preset
     * (testnet transfers remain demo-only, mainnet is read-only).
     */
    val readOnly: Boolean,
    /** Roadmap phase this network belongs to (1..3). */
    val phase: Int,
) {
    val isEvm: Boolean get() = chainIdHex != null
}

/**
 * Static catalog of connected mainnets plus the planned roadmap. Endpoints are
 * public, key-less providers; every one of them was verified reachable before
 * being listed. No balances, tokens or prices are defined here - adapters fetch
 * live data and unavailable data is shown as unavailable.
 */
object NetworkCatalog {

    val TRON_MAINNET = ConnectedNetwork(
        chain = Chain.TRON,
        networkId = "tron-mainnet",
        displayName = "TRON Mainnet",
        nativeSymbol = "TRX",
        chainIdHex = null,
        rpcUrl = "https://api.trongrid.io",
        fallbackRpcUrl = null,
        isMainnet = true,
        readOnly = true,
        phase = 1,
    )
    val ETHEREUM_MAINNET = ConnectedNetwork(
        chain = Chain.ETHEREUM,
        networkId = "ethereum-mainnet",
        displayName = "Ethereum",
        nativeSymbol = "ETH",
        chainIdHex = "0x1",
        rpcUrl = "https://ethereum-rpc.publicnode.com",
        fallbackRpcUrl = "https://cloudflare-eth.com",
        isMainnet = true,
        readOnly = true,
        phase = 1,
    )
    val BNB_MAINNET = ConnectedNetwork(
        chain = Chain.BNB_SMART_CHAIN,
        networkId = "bnb-mainnet",
        displayName = "BNB Smart Chain",
        nativeSymbol = "BNB",
        chainIdHex = "0x38",
        rpcUrl = "https://bsc-rpc.publicnode.com",
        fallbackRpcUrl = "https://bsc-dataseed.binance.org/",
        isMainnet = true,
        readOnly = true,
        phase = 1,
    )
    val BITCOIN_MAINNET = ConnectedNetwork(
        chain = Chain.BITCOIN,
        networkId = "bitcoin-mainnet",
        displayName = "Bitcoin",
        nativeSymbol = "BTC",
        chainIdHex = null,
        rpcUrl = "https://blockstream.info/api",
        fallbackRpcUrl = null,
        isMainnet = true,
        readOnly = true,
        phase = 1,
    )
    val SOLANA_MAINNET = ConnectedNetwork(
        chain = Chain.SOLANA,
        networkId = "solana-mainnet",
        displayName = "Solana",
        nativeSymbol = "SOL",
        chainIdHex = null,
        rpcUrl = "https://api.mainnet-beta.solana.com",
        fallbackRpcUrl = null,
        isMainnet = true,
        readOnly = true,
        phase = 1,
    )

    /** Connected networks in roadmap order. */
    val connected: List<ConnectedNetwork> = listOf(
        TRON_MAINNET,
        ETHEREUM_MAINNET,
        BNB_MAINNET,
        BITCOIN_MAINNET,
        SOLANA_MAINNET,
    )

    fun byChainId(chainId: String): ConnectedNetwork? =
        connected.firstOrNull { it.chain.id == chainId }

    fun byNetworkId(networkId: String): ConnectedNetwork? =
        connected.firstOrNull { it.networkId == networkId }

    fun forChain(chain: Chain): ConnectedNetwork? = connected.firstOrNull { it.chain == chain }

    /**
     * Planned roadmap entries. These are NOT connected: no adapter exists and
     * the UI shows them honestly as planned - never as supported.
     */
    data class PlannedNetwork(
        val displayName: String,
        val nativeSymbol: String,
        val phase: Int,
    )

    val planned: List<PlannedNetwork> = listOf(
        PlannedNetwork("Polygon", "POL", 2),
        PlannedNetwork("Arbitrum One", "ETH", 2),
        PlannedNetwork("Optimism", "ETH", 2),
        PlannedNetwork("Base", "ETH", 2),
        PlannedNetwork("Avalanche C-Chain", "AVAX", 2),
        PlannedNetwork("TON", "TON", 2),
        PlannedNetwork("XRP Ledger", "XRP", 3),
        PlannedNetwork("Cardano", "ADA", 3),
        PlannedNetwork("Sui", "SUI", 3),
        PlannedNetwork("Aptos", "APT", 3),
        PlannedNetwork("Dogecoin", "DOGE", 3),
        PlannedNetwork("Litecoin", "LTC", 3),
        PlannedNetwork("Bitcoin Cash", "BCH", 3),
    )
}

/** Chain the dashboard currently displays. Falls back to TRON when unset. */
fun UserPreferences.resolveActiveChain(): Chain =
    Chain.fromId(activeChain) ?: Chain.TRON
