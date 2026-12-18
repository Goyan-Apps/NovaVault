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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.ActionTile
import com.novavault.wallet.core.ui.components.CircleIconButton
import com.novavault.wallet.core.ui.components.DemoPortfolioCard
import com.novavault.wallet.core.ui.components.EmptyState
import com.novavault.wallet.core.ui.components.ErrorState
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.NovaLineChart
import com.novavault.wallet.core.ui.components.SourceBadge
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
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nativeId = "tron-native"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 120.dp),
    ) {
        // ---------- header: wallet pill + history / scan buttons ----------
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WalletPill(
                    label = state.wallet?.name ?: stringResource(R.string.app_name_home),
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

        // ---------- big balance hero ----------
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(18.dp))
                BalanceHero(
                    amountText = state.verifiedTotalText,
                    usdText = state.verifiedUsdReferenceText,
                    hidden = state.hidden,
                )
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
                    Spacer(Modifier.width(8.dp))
                    SourceBadge(DataSource.VERIFIED)
                }
            }
        }

        // ---------- action tiles: Send / Receive / Swap / Assets ----------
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
                    onClick = { onOpenSend(nativeId) },
                    modifier = Modifier.weight(1f),
                )
                ActionTile(
                    label = stringResource(R.string.home_receive),
                    iconRes = UiR.drawable.ic_receive,
                    onClick = { onOpenReceive(nativeId) },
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
                    label = stringResource(R.string.home_assets),
                    iconRes = UiR.drawable.ic_plus,
                    onClick = onOpenAssets,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // ---------- tokens section ----------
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
            state.loading && state.verifiedBalances.isEmpty() -> item { SkeletonList(rows = 4) }
            state.verifiedBalances.isEmpty() && state.balancesError != null -> item {
                ErrorState(
                    message = state.balancesError ?: "Network data unavailable right now.",
                    onRetry = { viewModel.refresh() },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            state.verifiedBalances.isEmpty() -> item {
                EmptyState(
                    iconRes = UiR.drawable.ic_wallet,
                    title = stringResource(R.string.home_no_assets_title),
                    message = stringResource(R.string.home_no_assets_body),
                )
            }
            else -> items(state.verifiedBalances.size) { i ->
                val balance = state.verifiedBalances[i]
                TokenRow(
                    symbol = balance.asset.symbol,
                    name = balance.asset.name,
                    glyph = balance.asset.glyph,
                    logoUrl = null,
                    amountText = if (balance.decimalsKnown) Format.amount(balance.normalizedAmount) else balance.rawAmount,
                    subText = if (balance.decimalsKnown) {
                        balance.asset.contractAddress?.let { Format.shortAddress(it, 4, 6) } ?: "Native asset"
                    } else "Contract: " + Format.shortAddress(balance.asset.contractAddress ?: "", 4, 6),
                    source = DataSource.VERIFIED,
                    onClick = { onOpenAsset(balance.asset.id) },
                )
            }
        }

        // ---------- reference chart ----------
        item {
            when (state.chart) {
                is ChartUiState.Loading -> {}
                is ChartUiState.Data -> ChartCard(state.chart)
                is ChartUiState.Unavailable -> {}
            }
        }

        // ---------- demo portfolio (simulated) ----------
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBalanceStudio)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    stringResource(R.string.home_demo_section),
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
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(R.string.home_open_studio),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
        if (state.demoAssets.isEmpty()) {
            item {
                EmptyState(
                    iconRes = UiR.drawable.ic_edit,
                    title = stringResource(R.string.home_demo_empty_title),
                    message = stringResource(R.string.home_demo_empty_body),
                    actionLabel = stringResource(R.string.home_open_studio),
                    onAction = onOpenBalanceStudio,
                )
            }
        } else {
            item {
                DemoPortfolioCard(
                    title = stringResource(R.string.home_demo_portfolio_title),
                    amountText = state.demoTotalUsdText ?: "$0.00",
                    subText = stringResource(R.string.home_demo_portfolio_sub),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            items(state.demoAssets.size) { i ->
                val asset = state.demoAssets[i]
                TokenRow(
                    symbol = asset.symbol,
                    name = asset.name,
                    glyph = asset.glyph,
                    logoUrl = asset.logoUrl,
                    amountText = Format.amount(asset.amount),
                    subText = if (asset.isRealToken) {
                        stringResource(R.string.home_demo_real_token_sub)
                    } else {
                        stringResource(R.string.home_demo_asset_sub)
                    },
                    source = DataSource.SIMULATED,
                    onClick = onOpenBalanceStudio,
                )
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

@Composable
private fun BalanceHero(
    amountText: String?,
    usdText: String?,
    hidden: Boolean,
) {
    Column {
        Text(
            text = when {
                hidden -> "\u2022\u2022\u2022\u2022\u2022\u2022"
                usdText != null -> usdText
                amountText != null -> amountText
                else -> "$0.00"
            },
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = when {
                hidden -> stringResource(R.string.home_balances_hidden)
                usdText != null -> stringResource(R.string.home_hero_trx_sub, amountText ?: "0")
                amountText != null -> stringResource(R.string.home_usd_reference, usdText ?: "")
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

/** Trust-style token list row: avatar, name + sub text, right-aligned value + badge. */
@Composable
internal fun TokenRow(
    symbol: String,
    name: String,
    glyph: String,
    amountText: String,
    subText: String,
    source: DataSource,
    onClick: () -> Unit,
    logoUrl: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        TokenAvatar(symbol = symbol, glyph = glyph, size = 40.dp, imageUrl = logoUrl)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = amountText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = subText,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            SourceBadge(source)
        }
    }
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
