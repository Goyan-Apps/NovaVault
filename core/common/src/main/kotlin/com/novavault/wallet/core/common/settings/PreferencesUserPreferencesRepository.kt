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

    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val language = stringPreferencesKey("language")
        val hideBalances = booleanPreferencesKey("hide_balances")
        val endpointId = stringPreferencesKey("endpoint_id")
        val customEndpointUrl = stringPreferencesKey("custom_endpoint_url")
        val iconAliasKey = stringPreferencesKey("icon_alias_key")
        val activeWalletId = longPreferencesKey("active_wallet_id")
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
            endpointId = p[Keys.endpointId] ?: TronEndpoint.NILE_ID,
            customEndpointUrl = p[Keys.customEndpointUrl],
            iconAliasKey = p[Keys.iconAliasKey] ?: "default",
            activeWalletId = p[Keys.activeWalletId],
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) = dataStore.edit { it[Keys.theme] = mode.name }.let { }
    override suspend fun setLanguage(language: LanguageOption) = dataStore.edit { it[Keys.language] = language.name }.let { }
    override suspend fun setHideBalances(hidden: Boolean) = dataStore.edit { it[Keys.hideBalances] = hidden }.let { }
    override suspend fun setIconAliasKey(key: String) = dataStore.edit { it[Keys.iconAliasKey] = key }.let { }

    override suspend fun setEndpoint(id: String, customUrl: String?) = dataStore.edit {
        it[Keys.endpointId] = id
        customUrl?.let { url -> it[Keys.customEndpointUrl] = url } ?: it.remove(Keys.customEndpointUrl)
    }.let { }

    override suspend fun setActiveWalletId(walletId: Long?) = dataStore.edit {
        walletId?.let { v -> it[Keys.activeWalletId] = v } ?: it.remove(Keys.activeWalletId)
    }.let { }
}

fun UserPreferences.resolveEndpoint(): TronEndpoint {
    val preset = TronEndpoint.byId(endpointId)
    return when {
        preset != null -> preset
        endpointId == TronEndpoint.CUSTOM_ID && customEndpointUrl != null &&
            EndpointPolicy.looksValid(customEndpointUrl) ->
            TronEndpoint(TronEndpoint.CUSTOM_ID, "Custom (testnet)", EndpointPolicy.normalize(customEndpointUrl))
        else -> TronEndpoint.NILE
    }
}
