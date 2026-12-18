package com.novavault.wallet.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.settings.NetworkKind
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.common.settings.resolveNetwork
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.IdentityPill
import com.novavault.wallet.core.ui.components.ListDivider
import com.novavault.wallet.core.ui.components.ScreenHeader
import com.novavault.wallet.core.ui.components.SettingsRow
import com.novavault.wallet.core.ui.components.WarningBanner

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenWallets: () -> Unit,
    onOpenPreferences: () -> Unit,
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
            .statusBarsPadding(),
    ) {
        ScreenHeader(
            title = stringResource(R.string.settings_title),
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // ---------- promo card: Balance Studio (like the premium card) ----------
            StudioPromoCard(onOpenBalanceStudio)

            Spacer(Modifier.height(8.dp))
            // ---------- group 1: wallets & QR ----------
            SettingsRow(
                label = stringResource(R.string.settings_wallets),
                iconRes = UiR.drawable.ic_wallet,
                onClick = onOpenWallets,
            )
            SettingsRow(
                label = stringResource(R.string.settings_receive_qr),
                iconRes = UiR.drawable.ic_qr,
                onClick = onOpenWallets,
            )
            ListDivider()

            // ---------- group 2: preferences / security / network ----------
            SettingsRow(
                label = stringResource(R.string.settings_preferences),
                iconRes = UiR.drawable.ic_gear,
                onClick = onOpenPreferences,
            )
            SettingsRow(
                label = stringResource(R.string.settings_security),
                iconRes = UiR.drawable.ic_lock,
                onClick = onOpenSecurity,
            )
            NetworkRow(prefs.networkId, onOpenNetwork)
            ListDivider()

            // ---------- group 3: studios & about ----------
            SettingsRow(
                label = stringResource(R.string.settings_icon_studio),
                iconRes = UiR.drawable.ic_edit,
                onClick = onOpenIconStudio,
            )
            SettingsRow(
                label = stringResource(R.string.settings_about),
                iconRes = UiR.drawable.ic_info,
                onClick = onOpenAbout,
            )
            ListDivider()

            Spacer(Modifier.height(16.dp))
            WarningBanner(
                severity = com.novavault.wallet.core.ui.components.BannerSeverity.INFO,
                title = stringResource(R.string.settings_testnet_note_title),
                message = stringResource(R.string.settings_testnet_note_body),
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StudioPromoCard(onOpenBalanceStudio: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onOpenBalanceStudio)
            .padding(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.settings_balance_studio_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(R.string.settings_balance_studio_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.settings_balance_studio_cta),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onOpenBalanceStudio)
                .padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun NetworkRowLabel(currentNetworkId: String): String {
    val network = TronNetwork.byId(currentNetworkId)
    return when {
        network == null -> stringResource(R.string.settings_network_custom)
        network.kind == NetworkKind.MAINNET -> stringResource(R.string.settings_network_mainnet_ro)
        else -> network.label
    }
}

@Composable
private fun NetworkRow(currentNetworkId: String, onClick: () -> Unit) {
    val network = TronNetwork.byId(currentNetworkId)
    SettingsRow(
        label = stringResource(R.string.settings_network),
        iconRes = UiR.drawable.ic_server,
        onClick = onClick,
        subtitle = NetworkRowLabel(currentNetworkId),
        trailing = {
            if (network?.kind == NetworkKind.MAINNET) {
                IdentityPill(text = "READ ONLY", color = MaterialTheme.colorScheme.error)
            }
        },
    )
}
