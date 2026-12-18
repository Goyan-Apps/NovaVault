package com.novavault.wallet.core.common.settings

import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    val current: UserPreferences

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setLanguage(language: LanguageOption)
    suspend fun setHideBalances(hidden: Boolean)

    /** Selects the active TRON network. Custom URLs are testnet-only. */
    suspend fun setNetwork(id: String, customUrl: String?)

    suspend fun setIconAliasKey(key: String)
    suspend fun setActiveWalletId(walletId: Long?)
}
