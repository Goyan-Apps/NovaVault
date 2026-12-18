package com.novavault.wallet.feature.markets.discover

import com.novavault.wallet.feature.markets.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.CircleIconButton
import com.novavault.wallet.core.ui.components.ErrorState
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.NovaLineChart
import com.novavault.wallet.core.ui.components.NovaSearchField
import com.novavault.wallet.core.ui.components.SkeletonList
import com.novavault.wallet.core.ui.components.TokenAvatar
import com.novavault.wallet.core.ui.theme.NovaColors
import java.util.Locale

@Composable
fun DiscoverScreen(
    onOpenSwap: () -> Unit,
    onOpenBalanceStudio: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiscoverViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        // ---------- header: centered title + refresh / search ----------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.discover_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                CircleIconButton(
                    iconRes = UiR.drawable.ic_refresh,
                    contentDescription = stringResource(R.string.discover_refresh),
                    onClick = { viewModel.pullToRefresh() },
                )
            }
        }

        when (val s = state) {
            is MarketsState.Loading -> SkeletonList(rows = 8)
            is MarketsState.Error -> ErrorState(message = s.message, onRetry = { viewModel.retry() })
            is MarketsState.Data -> MarketsContent(
                state = s,
                viewModel = viewModel,
                onOpenSwap = onOpenSwap,
                onOpenBalanceStudio = onOpenBalanceStudio,
            )
        }
    }
}

@Composable
private fun MarketsContent(
    state: MarketsState.Data,
    viewModel: DiscoverViewModel,
    onOpenSwap: () -> Unit,
    onOpenBalanceStudio: () -> Unit,
) {
    val rows = viewModel.visibleMarkets()
    val top = viewModel.topTraded()

    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 120.dp)) {
        // ---------- quick access cards (like Predictions / Meme Rush) ----------
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickCard(
                    label = stringResource(com.novavault.wallet.feature.markets.R.string.swap_title),
                    iconRes = UiR.drawable.ic_swap,
                    onClick = onOpenSwap,
                    modifier = Modifier.weight(1f),
                )
                QuickCard(
                    label = stringResource(R.string.discover_open_studio),
                    iconRes = UiR.drawable.ic_database,
                    onClick = onOpenBalanceStudio,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // ---------- top traded (24h) horizontal cards ----------
        if (top.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.discover_top_traded),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    top.forEach { market ->
                        TopTradedCard(market)
                    }
                }
            }
        }

        // ---------- search + filters ----------
        item {
            NovaSearchField(
                value = state.query,
                onValueChange = { viewModel.setQuery(it) },
                placeholder = stringResource(R.string.discover_search),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                MarketFilter.entries.forEach { filter ->
                    FilterChip(label = filter.label(), selected = state.filter == filter) {
                        viewModel.setFilter(filter)
                    }
                }
            }
        }

        // ---------- market rows ----------
        if (rows.isEmpty()) {
            item {
                ErrorState(message = stringResource(R.string.discover_none), onRetry = null)
            }
        } else {
            items(rows, key = { it.id }) { market ->
                MarketRow(market)
            }
        }

        item {
            Text(
                text = cachedLabel(state.cachedAtMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun MarketFilter.label(): String = when (this) {
    MarketFilter.ALL -> stringResource(R.string.discover_filter_all)
    MarketFilter.GAINERS -> stringResource(R.string.discover_filter_gainers)
    MarketFilter.LOSERS -> stringResource(R.string.discover_filter_losers)
}

@Composable
private fun QuickCard(
    label: String,
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TopTradedCard(market: com.novavault.wallet.core.network.model.CoinMarket) {
    NovaCard(
        cornerRadius = 22.dp,
        modifier = Modifier.width(150.dp),
        contentPadding = 14.dp,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokenAvatar(symbol = market.symbol, glyph = market.symbol.take(2), size = 24.dp, imageUrl = market.imageUrl)
                Spacer(Modifier.width(8.dp))
                Text(
                    market.symbol,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            market.priceUsd?.let {
                Text(
                    "$" + String.format(Locale.US, "%,.2f", it),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            market.change24hPercent?.let { change ->
                val positive = change >= 0
                Text(
                    (if (positive) "+" else "") + String.format(Locale.US, "%.2f%%", change),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (positive) NovaColors.TrustGreen else NovaColors.TrustRed,
                )
            }
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun cachedLabel(atMs: Long?): String {
    if (atMs == null) return stringResource(R.string.discover_source)
    return stringResource(R.string.discover_cached, Format.relativeTime(atMs))
}

@Composable
private fun MarketRow(market: com.novavault.wallet.core.network.model.CoinMarket) {
    val change = market.change24hPercent
    val positive = (change ?: 0.0) >= 0
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        TokenAvatar(symbol = market.symbol, glyph = market.symbol.take(2), size = 40.dp, imageUrl = market.imageUrl)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1.1f)) {
            Text(market.symbol, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                market.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (market.sparkline.size >= 2) {
            NovaLineChart(
                points = market.sparkline.map { it.toFloat() },
                lineColor = if (positive) NovaColors.TrustGreen else NovaColors.TrustRed,
                fillTopColor = if (positive) NovaColors.TrustGreen.copy(alpha = 0.30f) else NovaColors.TrustRed.copy(alpha = 0.30f),
                modifier = Modifier
                    .weight(0.9f)
                    .height(36.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(horizontalAlignment = Alignment.End) {
            market.priceUsd?.let { price ->
                Text(
                    "$" + String.format(Locale.US, "%,.2f", price),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            change?.let { c ->
                Text(
                    (if (positive) "+" else "") + String.format(Locale.US, "%.2f%%", c),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (positive) NovaColors.TrustGreen else NovaColors.TrustRed,
                )
            }
        }
    }
}
