package com.novavault.wallet.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.settings.LanguageOption
import com.novavault.wallet.core.common.settings.ThemeMode
import com.novavault.wallet.core.ui.components.ListDivider
import com.novavault.wallet.core.ui.components.PreferenceRow
import com.novavault.wallet.core.ui.components.ScreenHeader

/**
 * Trust-style preferences screen: bold title + gray subtitle rows.
 * Theme / Language / Hide balances live here, each on its own row, and every
 * change persists immediately through the settings ViewModel.
 */
@Composable
fun PreferencesScreen(
    onBack: () -> Unit,
    onOpenNetwork: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    var themeDialog by remember { mutableStateOf(false) }
    var languageDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        ScreenHeader(
            title = stringResource(R.string.preferences_title),
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(4.dp))

            // ---------- theme ----------
            PreferenceRow(
                title = stringResource(R.string.settings_theme),
                subtitle = themeLabel(prefs.themeMode),
                onClick = { themeDialog = true },
            )
            ListDivider()

            // ---------- language ----------
            PreferenceRow(
                title = stringResource(R.string.settings_language),
                subtitle = languageLabel(prefs.language),
                onClick = { languageDialog = true },
            )
            ListDivider()

            // ---------- hide balances ----------
            PreferenceRow(
                title = stringResource(R.string.settings_hide_balances),
                subtitle = if (prefs.hideBalances) {
                    stringResource(R.string.settings_hide_balances_on)
                } else {
                    stringResource(R.string.settings_hide_balances_off)
                },
                onClick = { viewModel.setHideBalances(!prefs.hideBalances) },
                trailing = {
                    Switch(
                        checked = prefs.hideBalances,
                        onCheckedChange = { viewModel.setHideBalances(it) },
                    )
                },
            )
            ListDivider()

            // ---------- node settings ----------
            PreferenceRow(
                title = stringResource(R.string.settings_network),
                subtitle = stringResource(R.string.preferences_network_sub),
                onClick = onOpenNetwork,
            )

            Spacer(Modifier.height(32.dp))
        }
    }

    if (themeDialog) {
        OptionDialog(
            title = stringResource(R.string.settings_theme),
            options = ThemeMode.entries.map { themeLabel(it) },
            selectedIndex = ThemeMode.entries.indexOf(prefs.themeMode),
            onSelect = { index ->
                viewModel.setTheme(ThemeMode.entries[index])
                themeDialog = false
            },
            onDismiss = { themeDialog = false },
        )
    }
    if (languageDialog) {
        OptionDialog(
            title = stringResource(R.string.settings_language),
            options = LanguageOption.entries.map { languageLabel(it) },
            selectedIndex = LanguageOption.entries.indexOf(prefs.language),
            onSelect = { index ->
                viewModel.setLanguage(LanguageOption.entries[index])
                languageDialog = false
            },
            onDismiss = { languageDialog = false },
        )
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
private fun OptionDialog(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEachIndexed { index, label ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = index == selectedIndex, onClick = { onSelect(index) })
                            .padding(vertical = 6.dp),
                    ) {
                        RadioButton(selected = index == selectedIndex, onClick = { onSelect(index) })
                        Spacer(Modifier.height(0.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
        },
    )
}
