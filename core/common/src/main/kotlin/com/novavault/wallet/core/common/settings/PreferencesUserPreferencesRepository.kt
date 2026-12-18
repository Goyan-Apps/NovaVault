package com.novavault.wallet.core.common.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesUserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesRepository {

    /** DataStore key prefix for per-chain watch-only public addresses. */
    private val WATCH_PREFIX = "watch_addr_"

    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val language = stringPreferencesKey("language")
        val hideBalances = booleanPreferencesKey("hide_balances")
        // "endpoint_id" keeps its historical key so v1 installs migrate silently.
        val networkId = stringPreferencesKey("endpoint_id")
        val customEndpointUrl = stringPreferencesKey("custom_endpoint_url")
        val iconAliasKey = stringPreferencesKey("icon_alias_key")
        val activeWalletId = longPreferencesKey("active_wallet_id")
        val appName = stringPreferencesKey("app_name")
        val activeChain = stringPreferencesKey("active_chain")
    }

    override val current: UserPreferences
        get() = runCatching { kotlinx.coroutines.runBlocking { preferences.first() } }
            .getOrDefault(UserPreferences())

    override val preferences: Flow<UserPreferences> = dataStore.data.map { p ->
        UserPreferences(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.theme] ?: ThemeMode.SYSTEM.name) }
                .getOrDefault(ThemeMode.SYSTEM),
            language = runCatching { LanguageOption.valueOf(p[Keys.language] ?: LanguageOption.SYSTEM.name) }
                .getOrDefault(LanguageOption.SYSTEM),
            hideBalances = p[Keys.hideBalances] ?: false,
            networkId = p[Keys.networkId] ?: TronNetwork.NILE_ID,
            customEndpointUrl = p[Keys.customEndpointUrl],
            iconAliasKey = p[Keys.iconAliasKey] ?: "default",
            activeWalletId = p[Keys.activeWalletId],
            appName = p[Keys.appName]?.trim()?.takeIf { it.isNotEmpty() },
            activeChain = p[Keys.activeChain] ?: "tron",
            watchAddresses = p.asMap()
                .keys
                .filter { it.name.startsWith(WATCH_PREFIX) }
                .mapNotNull { key ->
                    val chainId = key.name.removePrefix(WATCH_PREFIX)
                    (p[key] as? String)?.trim()?.takeIf { it.isNotEmpty() }?.let { chainId to it }
                }
                .toMap(),
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) = dataStore.edit { it[Keys.theme] = mode.name }.let { }
    override suspend fun setLanguage(language: LanguageOption) = dataStore.edit { it[Keys.language] = language.name }.let { }
    override suspend fun setHideBalances(hidden: Boolean) = dataStore.edit { it[Keys.hideBalances] = hidden }.let { }
    override suspend fun setIconAliasKey(key: String) = dataStore.edit { it[Keys.iconAliasKey] = key }.let { }

    override suspend fun setAppName(name: String?) = dataStore.edit {
        val trimmed = name?.trim()
        if (trimmed.isNullOrEmpty()) it.remove(Keys.appName) else it[Keys.appName] = trimmed
    }.let { }

    override suspend fun setNetwork(id: String, customUrl: String?) = dataStore.edit {
        it[Keys.networkId] = id
        customUrl?.let { url -> it[Keys.customEndpointUrl] = url } ?: it.remove(Keys.customEndpointUrl)
    }.let { }

    override suspend fun setActiveWalletId(walletId: Long?) = dataStore.edit {
        walletId?.let { v -> it[Keys.activeWalletId] = v } ?: it.remove(Keys.activeWalletId)
    }.let { }

    override suspend fun setActiveChain(chainId: String) = dataStore.edit {
        if (chainId.isBlank() || chainId == "tron") {
            it.remove(Keys.activeChain) // TRON is the default
        } else {
            it[Keys.activeChain] = chainId
        }
    }.let { }

    /**
     * Stores a watch-only PUBLIC address for a chain. Values are validated by
     * the caller (the chain adapter); nothing here ever stores key material.
     */
    override suspend fun setWatchAddress(chainId: String, address: String?) = dataStore.edit {
        val key = stringPreferencesKey(WATCH_PREFIX + chainId)
        val trimmed = address?.trim()
        if (trimmed.isNullOrEmpty()) it.remove(key) else it[key] = trimmed
    }.let { }
}

/** Resolves the stored network selection into a concrete [TronNetwork]. */
fun UserPreferences.resolveNetwork(): TronNetwork {
    val preset = TronNetwork.byId(networkId)
    return when {
        preset != null -> preset
        networkId == TronNetwork.CUSTOM_ID && customEndpointUrl != null &&
            EndpointPolicy.looksValid(customEndpointUrl) &&
            !EndpointPolicy.isKnownMainnet(customEndpointUrl) ->
            TronNetwork(
                id = TronNetwork.CUSTOM_ID,
                label = "Custom (testnet)",
                baseUrl = EndpointPolicy.normalize(customEndpointUrl ?: ""),
                kind = NetworkKind.TESTNET,
                readOnly = false,
                description = "User provided https testnet endpoint.",
            )
        else -> TronNetwork.NILE
    }
}
