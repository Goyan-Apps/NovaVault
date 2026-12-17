package com.novavault.wallet.core.common.model

/**
 * Provenance of every number shown in the UI.
 *
 * [VERIFIED]  - fetched live from the configured testnet RPC/API endpoint.
 * [SIMULATED] - created inside Balance Studio, purely local demo data.
 * [UNAVAILABLE]- network/provider returned nothing usable; no data is fabricated.
 *
 * This enum is the backbone of the app honesty policy: simulated balances are never
 * merged into verified blockchain balances, and every UI element labels its source.
 */
enum class DataSource(val label: String, val isBlockchainData: Boolean) {
    VERIFIED("Verified", true),
    SIMULATED("Demo", false),
    UNAVAILABLE("Unavailable", false),
}
