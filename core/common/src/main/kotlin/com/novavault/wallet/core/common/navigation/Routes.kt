package com.novavault.wallet.core.common.navigation

/**
 * Central route table. Kept as plain constants so multi-module navigation stays
 * type-safe-ish without dragging the navigation dependency into every feature.
 */
object Routes {
    // Onboarding (shown when no wallet profile exists yet)
    const val ONBOARDING = "onboarding"
    const val ONBOARDING_CREATE = "onboarding/create"
    const val ONBOARDING_IMPORT = "onboarding/import"

    // Bottom navigation tabs
    const val HOME = "main/home"
    const val DISCOVER = "main/discover"
    const val SWAP = "main/swap"
    const val ACTIVITY = "main/activity"
    const val SETTINGS = "main/settings"

    // Assets
    const val ASSETS_LIST = "main/assets"
    const val ASSET_DETAIL = "main/assets/detail/{assetId}"
    const val RECEIVE = "main/receive/{assetId}"
    const val SEND = "main/send/{assetId}"
    const val TOKEN_SELECTOR = "main/selector"

    // Settings sub screens
    const val WALLET_MANAGEMENT = "main/settings/wallets"
    const val BACKUP_EDUCATION = "main/settings/wallets/backup"
    const val NETWORK_SETTINGS = "main/settings/network"
    const val SECURITY_INFO = "main/settings/security"
    const val ABOUT = "main/settings/about"
    const val PREFERENCES = "main/settings/preferences"

    // Studios
    const val BALANCE_STUDIO = "main/balance-studio"
    const val ICON_STUDIO = "main/icon-studio"

    /**
     * The five top-level destinations of the app. The floating bottom bar shows
     * the first three as pill icons; ACTIVITY and SETTINGS are opened from the
     * home header (clock / gear) like the reference design.
     */
    val topLevel: List<String> = listOf(HOME, DISCOVER, SWAP, ACTIVITY, SETTINGS)

    /** Routes that show the floating pill bottom bar. */
    val bottomBarRoutes: List<String> = listOf(HOME, DISCOVER, SWAP)

    fun assetDetail(assetId: String): String = "main/assets/detail/$assetId"
    fun receive(assetId: String): String = "main/receive/$assetId"
    fun send(assetId: String): String = "main/send/$assetId"
}
