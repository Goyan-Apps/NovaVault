package com.novavault.wallet.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.CircleIconButton
import com.novavault.wallet.core.ui.components.EmptyState
import com.novavault.wallet.core.ui.components.ErrorState
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.NovaLineChart
import com.novavault.wallet.core.ui.components.SkeletonList
import com.novavault.wallet.core.ui.components.StatusPill
import com.novavault.wallet.core.ui.components.TokenAvatar
import com.novavault.wallet.core.ui.components.WalletPill
import com.novavault.wallet.core.ui.theme.NovaColors

@Composable
fun HomeScreen(
    onOpenAsset: (String) -> Unit,
    onOpenReceive: (String) -> Unit,
    onOpenSend: (String) -> Unit,
    onOpenAssets: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenBalanceStudio: () -> Unit,
    onOpenWallets: () -> Unit,
    onOpenSwap: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nativeId = "tron-native"
    var showBuyInfo by remember { mutableStateOf(false) }
    var showReadOnlyInfo by remember { mutableStateOf(false) }
    var showWatchInfo by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 120.dp),
    ) {
        // ---------- header: NovaVault branding pill + history / scan ----------
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WalletPill(
                    label = state.appName ?: stringResource(R.string.app_name_home),
                    iconRes = UiR.drawable.ic_wallet,
                    onClick = onOpenWallets,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.weight(1f))
                CircleIconButton(
                    iconRes = UiR.drawable.ic_clock,
                    contentDescription = stringResource(R.string.home_recent_activity),
                    onClick = onOpenActivity,
                )
                Spacer(Modifier.width(10.dp))
                CircleIconButton(
                    iconRes = UiR.drawable.ic_qr,
                    contentDescription = stringResource(R.string.home_receive),
                    onClick = { onOpenReceive(nativeId) },
                )
            }
        }

        if (state.isMainnet) {
            item { MainnetBanner() }
        }

        // ---------- combined portfolio hero ----------
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(18.dp))
                BalanceHero(state)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        label = when {
                            state.network.checking -> "checking..."
                            state.network.reachable == true -> state.network.endpointLabel
                            else -> state.network.endpointLabel + " offline"
                        },
                        isReachable = state.network.reachable == true,
                    )
                }
            }
        }

        // ---------- action tiles: Send / Receive / Swap / Buy ----------
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionTile(
                    label = stringResource(R.string.home_send),
                    iconRes = UiR.drawable.ic_send,
                    onClick = {
                        // TRON keeps its existing send flow (testnet demo / mainnet
                        // guard); all other chains are strictly watch-only here
                        if (state.isTron) onOpenSend(nativeId) else showReadOnlyInfo = true
                    },
                    modifier = Modifier.weight(1f),
                )
                ActionTile(
                    label = stringResource(R.string.home_receive),
                    iconRes = UiR.drawable.ic_receive,
                    onClick = {
                        if (!state.isTron) {
                            showWatchInfo = true
                        } else {
                            onOpenReceive(nativeId)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                ActionTile(
                    label = stringResource(R.string.home_swap),
                    iconRes = UiR.drawable.ic_swap,
                    onClick = onOpenSwap,
                    highlighted = true,
                    modifier = Modifier.weight(1f),
                )
                ActionTile(
                    label = stringResource(R.string.home_buy),
                    iconRes = UiR.drawable.ic_plus,
                    onClick = { showBuyInfo = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // ---------- tokens section (verified + Balance Studio, one list) ----------
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAssets)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    stringResource(R.string.home_tokens),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    painterResource(UiR.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        when {
            state.loading && state.tokenRows.isEmpty() -> item { SkeletonList(rows = 4) }
            state.tokenRows.isEmpty() && state.balancesError != null -> item {
                ErrorState(
                    message = state.balancesError ?: "Network data unavailable right now.",
                    onRetry = { viewModel.refresh() },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            state.tokenRows.isEmpty() && state.needsWatchAddress -> item {
                EmptyState(
                    iconRes = UiR.drawable.ic_eye,
                    title = stringResource(R.string.home_watch_missing_title),
                    message = stringResource(R.string.home_watch_missing_body),
                )
                androidx.compose.material3.TextButton(
                    onClick = onOpenNetworkSettings,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(stringResource(R.string.home_watch_open_settings))
                }
            }
            state.tokenRows.isEmpty() -> item {
                EmptyState(
                    iconRes = UiR.drawable.ic_wallet,
                    title = stringResource(R.string.home_no_assets_title),
                    message = stringResource(R.string.home_no_assets_body),
                )
            }
            else -> {
                items(state.tokenRows.size, key = { state.tokenRows[it].key }) { i ->
                    // capture the row at composition time so a click that races a
                    // list update can never read a stale index
                    val row = state.tokenRows[i]
                    TokenRow(
                        row = row,
                        onClick = {
                            if (row.assetId != null) onOpenAsset(row.assetId) else onOpenBalanceStudio()
                        },
                    )
                }
            }
        }

        // Balance Studio entry point: a compact row, never a large portfolio card.
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBalanceStudio)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(UiR.drawable.ic_edit),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.home_manage_studio),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painterResource(UiR.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // ---------- accessible indicator legend (not color-only) ----------
        item {
            Text(
                stringResource(R.string.home_indicators_legend),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        // ---------- reference chart ----------
        item {
            when (state.chart) {
                is ChartUiState.Loading -> {}
                is ChartUiState.Data -> ChartCard(state.chart)
                is ChartUiState.Unavailable -> {}
            }
        }

        // ---------- recent activity ----------
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenActivity)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    stringResource(R.string.home_recent_activity),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    painterResource(UiR.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (state.recentActivity.isEmpty()) {
            item {
                EmptyState(
                    iconRes = UiR.drawable.ic_pulse,
                    title = stringResource(R.string.home_no_activity_title),
                    message = state.activityError ?: stringResource(R.string.home_no_activity_body),
                )
            }
        } else {
            items(state.recentActivity.size) { i ->
                val tx = state.recentActivity[i]
                ActivityRow(tx, onOpenActivity)
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.home_data_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }

    if (showBuyInfo) {
        AlertDialog(
            onDismissRequest = { showBuyInfo = false },
            title = { Text(stringResource(R.string.home_buy_dialog_title)) },
            text = { Text(stringResource(R.string.home_buy_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { showBuyInfo = false }) {
                    Text(stringResource(R.string.home_buy_dialog_ok))
                }
            },
        )
    }
    if (showReadOnlyInfo) {
        AlertDialog(
            onDismissRequest = { showReadOnlyInfo = false },
            title = { Text(stringResource(R.string.home_readonly_dialog_title, state.activeChainLabel)) },
            text = { Text(stringResource(R.string.home_readonly_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { showReadOnlyInfo = false }) {
                    Text(stringResource(R.string.home_buy_dialog_ok))
                }
            },
        )
    }
    if (showWatchInfo) {
        AlertDialog(
            onDismissRequest = { showWatchInfo = false },
            title = { Text(stringResource(R.string.home_watch_dialog_title, state.activeChainLabel)) },
            text = { Text(stringResource(R.string.home_watch_dialog_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showWatchInfo = false
                    onOpenNetworkSettings()
                }) {
                    Text(stringResource(R.string.home_watch_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showWatchInfo = false }) {
                    Text(stringResource(R.string.btn_cancel_home))
                }
            },
        )
    }
}

@Composable
private fun MainnetBanner() {
    com.novavault.wallet.core.ui.components.WarningBanner(
        severity = com.novavault.wallet.core.ui.components.BannerSeverity.WARNING,
        title = "TRON Mainnet - READ ONLY",
        message = "You are viewing live mainnet data. Balances and history are real; transfers, signing and broadcasting are disabled in NovaVault.",
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

/** Combined headline: verified reference value + Balance Studio portfolio value. */
@Composable
private fun BalanceHero(state: HomeUiState) {
    val amountText = when {
        state.hidden -> "\u2022\u2022\u2022\u2022\u2022\u2022"
        state.combinedUsdText != null -> state.combinedUsdText
        state.verifiedUsdReferenceText != null -> state.verifiedUsdReferenceText
        state.verifiedTotalText != null -> state.verifiedTotalText
        else -> "$0.00"
    }
    val showOrangeDot = !state.hidden && state.hasSimulatedContribution

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val amountDescription = if (showOrangeDot && state.simulatedUsdText != null) {
                stringResource(R.string.home_hero_amount_sim_desc, amountText)
            } else {
                stringResource(R.string.home_hero_amount_desc, amountText)
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { contentDescription = amountDescription },
            )
            // 9dp orange marker: the total includes simulated Balance Studio values.
            if (showOrangeDot) {
                Spacer(Modifier.width(8.dp))
                val dotDescription = stringResource(R.string.home_dot_simulated)
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(NovaColors.SimulatedOrange)
                        .semantics { contentDescription = dotDescription },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = when {
                state.hidden -> stringResource(R.string.home_balances_hidden)
                state.hasSimulatedContribution && state.simulatedUsdText != null ->
                    stringResource(R.string.home_combined_sim_sub, state.simulatedUsdText)
                state.verifiedUsdReferenceText != null ->
                    stringResource(R.string.home_hero_trx_sub, state.verifiedTotalText ?: "0")
                state.verifiedTotalText != null ->
                    stringResource(R.string.home_usd_reference, state.verifiedUsdReferenceText ?: "")
                else -> stringResource(R.string.home_usd_reference, "$0.00")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ChartCard(state: ChartUiState) {
    NovaCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        contentPadding = 18.dp,
    ) {
        when (state) {
            is ChartUiState.Loading -> Unit
            is ChartUiState.Data -> {
                NovaLineChart(points = state.points, baseline = true)
                Spacer(Modifier.height(10.dp))
                Text(state.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            is ChartUiState.Unavailable -> Unit
        }
    }
}

/** Small colored provenance dot; the meaning is exposed to screen readers. */
@Composable
private fun IndicatorDot(indicator: TokenIndicator, size: androidx.compose.ui.unit.Dp = 8.dp) {
    val color = when (indicator) {
        TokenIndicator.VERIFIED -> NovaColors.TrustGreen
        TokenIndicator.SIMULATED -> NovaColors.SimulatedOrange
        TokenIndicator.UNAVAILABLE -> NovaColors.TrustRed
    }
    val description = stringResource(
        when (indicator) {
            TokenIndicator.VERIFIED -> R.string.home_dot_verified
            TokenIndicator.SIMULATED -> R.string.home_dot_simulated
            TokenIndicator.UNAVAILABLE -> R.string.home_dot_unavailable
        },
    )
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .semantics { contentDescription = description },
    )
}

/** Trust-style token list row: avatar, name + quantity, right-aligned value + dot. */
@Composable
internal fun TokenRow(
    row: HomeTokenRow,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        TokenAvatar(symbol = row.symbol, glyph = row.glyph, size = 40.dp, imageUrl = row.logoUrl)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = row.quantityText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = row.valueText ?: stringResource(R.string.home_price_na),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (row.valueText == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Spacer(Modifier.height(4.dp))
            IndicatorDot(row.indicator)
        }
    }
}

@Composable
private fun ActionTile(
    label: String,
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    com.novavault.wallet.core.ui.components.ActionTile(
        label = label,
        iconRes = iconRes,
        onClick = onClick,
        highlighted = highlighted,
        modifier = modifier,
    )
}

@Composable
private fun ActivityRow(
    tx: com.novavault.wallet.core.common.model.TxSummary,
    onOpenActivity: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenActivity)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(
                    if (tx.direction == com.novavault.wallet.core.common.model.TxDirection.IN) UiR.drawable.ic_arrow_in else UiR.drawable.ic_arrow_out,
                ),
                contentDescription = null,
                tint = if (tx.direction == com.novavault.wallet.core.common.model.TxDirection.IN) NovaColors.TrustGreen else NovaColors.TrustBlue,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${tx.kindText}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                Format.shortAddress(tx.counterparty ?: "", 5, 5),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                tx.amountText?.let { "${if (tx.direction == com.novavault.wallet.core.common.model.TxDirection.IN) "+" else "-"}${it} ${tx.assetSymbol}" } ?: tx.kindText,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                Format.relativeTime(tx.timestampMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
