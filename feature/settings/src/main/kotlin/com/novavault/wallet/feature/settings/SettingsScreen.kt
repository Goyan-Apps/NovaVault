package com.novavault.wallet.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.settings.LanguageOption
import com.novavault.wallet.core.common.settings.NetworkKind
import com.novavault.wallet.core.common.settings.ThemeMode
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.common.settings.resolveNetwork
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.IdentityPill
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.NovaChip
import com.novavault.wallet.core.ui.components.SectionHeader
import com.novavault.wallet.core.ui.components.WarningBanner

/** Space the floating bottom navigation bar occupies below the content. */
internal val SettingsBottomBarSpace = 104.dp

@Composable
fun SettingsScreen(
    onOpenWallets: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenBalanceStudio: () -> Unit,
    onOpenIconStudio: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        SectionHeader(stringResource(R.string.settings_appearance))

        // ---- Theme: its own card, its own label ----
        AppearanceCard(
            title = stringResource(R.string.settings_theme),
            subtitle = null,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    NovaChip(
                        label = themeLabel(mode),
                        selected = prefs.themeMode == mode,
                        onClick = { viewModel.setTheme(mode) },
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Language: its own card, its own label ----
        AppearanceCard(
            title = stringResource(R.string.settings_language),
            subtitle = stringResource(R.string.settings_language_hint),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageOption.entries.forEach { lang ->
                    NovaChip(
                        label = languageLabel(lang),
                        selected = prefs.language == lang,
                        onClick = { viewModel.setLanguage(lang) },
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Hide balances: its own card, its own label ----
        AppearanceCard(
            title = stringResource(R.string.settings_hide_balances),
            subtitle = stringResource(R.string.settings_hide_balances_hint),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (prefs.hideBalances) {
                        stringResource(R.string.settings_hide_balances_on)
                    } else {
                        stringResource(R.string.settings_hide_balances_off)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = prefs.hideBalances,
                    onCheckedChange = { viewModel.setHideBalances(it) },
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionHeader(stringResource(R.string.settings_management))
        SettingsLink(stringResource(R.string.settings_wallets), UiR.drawable.ic_wallet, onOpenWallets)
        NetworkLink(prefs.networkId, onOpenNetwork)
        SettingsLink(stringResource(R.string.settings_security), UiR.drawable.ic_shield, onOpenSecurity)

        Spacer(Modifier.height(20.dp))
        SectionHeader(stringResource(R.string.settings_studios))
        SettingsLink(stringResource(R.string.settings_balance_studio), UiR.drawable.ic_database, onOpenBalanceStudio)
        SettingsLink(stringResource(R.string.settings_icon_studio), UiR.drawable.ic_edit, onOpenIconStudio)

        Spacer(Modifier.height(20.dp))
        SectionHeader(stringResource(R.string.settings_about_section))
        SettingsLink(stringResource(R.string.settings_about), UiR.drawable.ic_info, onOpenAbout)

        Spacer(Modifier.height(20.dp))
        WarningBanner(
            severity = com.novavault.wallet.core.ui.components.BannerSeverity.INFO,
            title = stringResource(R.string.settings_testnet_note_title),
            message = stringResource(R.string.settings_testnet_note_body),
        )
        Spacer(Modifier.height(SettingsBottomBarSpace))
    }
}

@Composable
private fun AppearanceCard(
    title: String,
    subtitle: String?,
    content: @Composable () -> Unit,
) {
    NovaCard(contentPadding = 16.dp) {
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            subtitle?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun NetworkLink(currentNetworkId: String, onClick: () -> Unit) {
    val network = TronNetwork.byId(currentNetworkId)
    NovaCard(
        modifier = Modifier.padding(vertical = 4.dp),
        onClick = onClick,
        contentPadding = 16.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(UiR.drawable.ic_server), contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_network), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = when {
                        network == null -> stringResource(R.string.settings_network_custom)
                        network.kind == NetworkKind.MAINNET -> stringResource(R.string.settings_network_mainnet_ro)
                        else -> network.label
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (network?.kind == NetworkKind.MAINNET) {
                IdentityPill(text = "READ ONLY", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.width(8.dp))
            Icon(painterResource(UiR.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

@Composable
private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
    ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
    ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
}

@Composable
private fun languageLabel(option: LanguageOption): String = when (option) {
    LanguageOption.SYSTEM -> stringResource(R.string.settings_lang_system)
    LanguageOption.ENGLISH -> stringResource(R.string.settings_lang_english)
}

@Composable
private fun SettingsLink(label: String, iconRes: Int, onClick: () -> Unit) {
    NovaCard(
        modifier = Modifier.padding(vertical = 4.dp),
        onClick = onClick,
        contentPadding = 16.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(painterResource(UiR.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}
