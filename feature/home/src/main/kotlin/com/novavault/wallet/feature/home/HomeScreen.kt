package com.novavault.wallet.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.model.AssetKind
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.DemoPortfolioCard
import com.novavault.wallet.core.ui.components.EmptyState
import com.novavault.wallet.core.ui.components.ErrorState
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.NovaLineChart
import com.novavault.wallet.core.ui.components.NovaSearchField
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.SectionHeader
import com.novavault.wallet.core.ui.components.SecondaryButton
import com.novavault.wallet.core.ui.components.SkeletonCard
import com.novavault.wallet.core.ui.components.SkeletonList
import com.novavault.wallet.core.ui.components.SourceBadge
import com.novavault.wallet.core.ui.components.StatusPill
import com.novavault.wallet.core.ui.components.TokenAvatar
import com.novavault.wallet.core.ui.theme.NovaColors
import java.math.BigDecimal

@Composable
fun HomeScreen(
    onOpenAsset: (String) -> Unit,
    onOpenReceive: (String) -> Unit,
    onOpenSend: (String) -> Unit,
    onOpenAssets: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenBalanceStudio: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 108.dp),
    ) {
        item { Header(state) }
        if (state.isMainnet) {
            item { MainnetBanner() }
        }
        item {
            BalanceHero(
                amountText = state.verifiedTotalText,
                usdRef = state.verifiedUsdReferenceText,
                hidden = state.hidden,
                walletName = state.wallet?.name,
                address = state.wallet?.accounts?.firstOrNull()?.address,
            )
        }
        item { QuickActions(onOpenReceive, onOpenSend, onOpenAssets) }

        when {
            state.loading && state.verifiedBalances.isEmpty() -> item { SkeletonCard(height = 150) }
            else -> item { ChartCard(state.chart) }
        }

        item {
            Column {
                Spacer(Modifier.height(20.dp))
                SectionHeader(stringResource(R.string.home_demo_section)) {
                    TextButtonStyled(stringResource(R.string.home_open_studio), onOpenBalanceStudio)
                }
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
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            item {
                DemoAssetsPreview(state, onOpenBalanceStudio)
            }
        }

        item {
            Column {
                Spacer(Modifier.height(20.dp))
                SectionHeader(stringResource(R.string.home_assets_section)) {
                    TextButtonStyled(stringResource(R.string.home_see_all), onOpenAssets)
                }
            }
        }
        if (state.loading && state.verifiedBalances.isEmpty()) {
            item { SkeletonList(rows = 4) }
        } else if (state.verifiedBalances.isEmpty() && state.balancesError != null) {
            item {
                ErrorState(
                    message = state.balancesError ?: "Network data unavailable right now.",
                    onRetry = { viewModel.refresh() },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        } else if (state.verifiedBalances.isEmpty()) {
            item {
                EmptyState(
                    iconRes = UiR.drawable.ic_wallet,
                    title = stringResource(R.string.home_no_assets_title),
                    message = stringResource(R.string.home_no_assets_body),
                )
            }
        } else {
            items(state.verifiedBalances.size) { i ->
                val balance = state.verifiedBalances[i]
                AssetRow(
                    symbol = balance.asset.symbol,
                    name = balance.asset.name,
                    glyph = balance.asset.glyph,
                    amountText = if (balance.decimalsKnown) Format.amount(balance.normalizedAmount) else balance.rawAmount,
                    subText = if (balance.decimalsKnown) {
                        balance.asset.contractAddress?.let { Format.shortAddress(it, 4, 6) } ?: "Native asset"
                    } else "Contract: " + Format.shortAddress(balance.asset.contractAddress ?: "", 4, 6),
                    source = DataSource.VERIFIED,
                    onClick = { onOpenAsset(balance.asset.id) },
                )
            }
        }

        item {
            Column {
                Spacer(Modifier.height(20.dp))
                SectionHeader(stringResource(R.string.home_recent_activity)) {
                    TextButtonStyled(stringResource(R.string.home_see_all), onOpenActivity)
                }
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
                NovaCard(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    onClick = onOpenActivity,
                    contentPadding = 14.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(if (tx.direction == com.novavault.wallet.core.common.model.TxDirection.IN) UiR.drawable.ic_arrow_in else UiR.drawable.ic_arrow_out),
                            contentDescription = null,
                            tint = if (tx.direction == com.novavault.wallet.core.common.model.TxDirection.IN) NovaColors.Mint400 else NovaColors.Azure400,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${tx.kindText}", style = MaterialTheme.typography.titleSmall)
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
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.home_data_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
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
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
    )
}

@Composable
private fun TextButtonStyled(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = NovaColors.Azure400,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickableStable(onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

private fun Modifier.clickableStable(onClick: () -> Unit): Modifier =
    this.then(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
    )

@Composable
private fun Header(state: HomeUiState) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.app_name_home), style = MaterialTheme.typography.titleLarge)
            state.wallet?.name?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        StatusPill(
            label = when {
                state.network.checking -> "checking..."
                state.network.reachable == true -> "${state.network.endpointLabel}"
                else -> state.network.endpointLabel + " offline"
            },
            isReachable = state.network.reachable == true,
        )
    }
}

@Composable
private fun BalanceHero(
    amountText: String?,
    usdRef: String?,
    hidden: Boolean,
    walletName: String?,
    address: String?,
) {
    Box(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(NovaColors.Azure500, NovaColors.Violet500)),
                    cornerRadius = CornerRadius(22.dp.toPx()),
                )
                drawRoundRect(
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                    size = androidx.compose.ui.geometry.Size(size.width, 56f),
                    cornerRadius = CornerRadius(22.dp.toPx()),
                )
            }
            .padding(22.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.home_verified_balance),
                    style = MaterialTheme.typography.titleMedium,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                )
                Spacer(Modifier.width(8.dp))
                SourceBadge(DataSource.VERIFIED)
            }
            Spacer(Modifier.height(10.dp))
            AnimatedContent(
                targetState = Pair(amountText, hidden),
                transitionSpec = { (slideInVertically { it / 2 } + fadeIn()).togetherWith(slideOutVertically { -it / 2 } + fadeOut()) },
                label = "balanceAnim",
            ) { (text, isHidden) ->
                Text(
                    text = if (isHidden) "\u2022\u2022\u2022\u2022\u2022\u2022" else "$text TRX",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = androidx.compose.ui.graphics.Color.White,
                )
            }
            usdRef?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.home_usd_reference, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                )
            }
            address?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    Format.shortAddress(it, 8, 8),
                    style = MaterialTheme.typography.labelMedium,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun QuickActions(
    onOpenReceive: (String) -> Unit,
    onOpenSend: (String) -> Unit,
    onOpenAssets: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val nativeId = "tron-native"
        SecondaryButton(
            text = stringResource(R.string.home_receive),
            onClick = { onOpenReceive(nativeId) },
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(
            text = stringResource(R.string.home_send),
            onClick = { onOpenSend(nativeId) },
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(
            text = stringResource(R.string.home_assets),
            onClick = onOpenAssets,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ChartCard(state: ChartUiState) {
    NovaCard(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        contentPadding = 18.dp,
    ) {
        when (state) {
            is ChartUiState.Loading -> SkeletonCard(height = 120, modifier = Modifier.padding(0.dp))
            is ChartUiState.Data -> {
                NovaLineChart(points = state.points, baseline = true)
                Spacer(Modifier.height(10.dp))
                Text(state.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            is ChartUiState.Unavailable -> {
                Text(
                    stringResource(R.string.home_chart_unavailable),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DemoAssetsPreview(state: HomeUiState, onOpenBalanceStudio: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        state.demoAssets.take(3).forEach { asset ->
            AssetRow(
                symbol = asset.symbol,
                name = asset.name,
                glyph = asset.glyph,
                imageUrl = asset.logoUrl,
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
        if (state.demoAssets.size > 3) {
            Text(
                stringResource(R.string.home_demo_more, state.demoAssets.size - 3),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
    }
}

@Composable
private fun AssetRow(
    symbol: String,
    name: String,
    glyph: String,
    amountText: String,
    subText: String,
    source: DataSource,
    onClick: () -> Unit,
    imageUrl: String? = null,
) {
    NovaCard(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        onClick = onClick,
        contentPadding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TokenAvatar(symbol = symbol, glyph = glyph, size = 40.dp, imageUrl = imageUrl)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(symbol, style = MaterialTheme.typography.titleMedium)
                Text(subText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(amountText, style = MaterialTheme.typography.titleMedium)
                SourceBadge(source)
            }
        }
    }
}
