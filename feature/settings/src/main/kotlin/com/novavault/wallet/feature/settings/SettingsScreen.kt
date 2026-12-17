package com.novavault.wallet.feature.settings

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.settings.LanguageOption
import com.novavault.wallet.core.common.settings.ThemeMode
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.SectionHeader
import com.novavault.wallet.core.ui.components.WarningBanner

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
        NovaCard(contentPadding = 16.dp) {
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    val selected = prefs.themeMode == mode
                    Text(
                        text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .androidClickable(onClick = { viewModel.setTheme(mode) })
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_hide_balances), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = prefs.hideBalances, onCheckedChange = { viewModel.setHideBalances(it) })
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    LanguageOption.entries.forEach { lang ->
                        val selected = prefs.language == lang
                        Text(
                            text = if (lang == LanguageOption.SYSTEM) stringResource(R.string.settings_lang_system) else "English",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .androidClickable(onClick = { viewModel.setLanguage(lang) })
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionHeader(stringResource(R.string.settings_management))
        SettingsLink(stringResource(R.string.settings_wallets), UiR.drawable.ic_wallet, onOpenWallets)
        SettingsLink(stringResource(R.string.settings_network), UiR.drawable.ic_server, onOpenNetwork)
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
        Spacer(Modifier.height(32.dp))
    }
}

private fun Modifier.androidClickable(onClick: () -> Unit): Modifier = this.then(
    Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
)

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
