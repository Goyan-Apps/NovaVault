package com.novavault.wallet.feature.markets.discover

import com.novavault.wallet.feature.markets.R
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.ui.R as UiR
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
    modifier: Modifier = Modifier,
    viewModel: DiscoverViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier = modifier.fillMaxSize()) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.discover_title), style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(R.string.discover_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { viewModel.pullToRefresh() }) {
                Icon(painterResource(UiR.drawable.ic_refresh), contentDescription = stringResource(R.string.discover_refresh))
            }
        }
        Spacer(Modifier.height(10.dp))
        NovaSearchField(
            value = (state as? MarketsState.Data)?.query ?: "",
            onValueChange = { viewModel.setQuery(it) },
            placeholder = stringResource(R.string.discover_search),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(8.dp))
        when (val s = state) {
            is MarketsState.Loading -> SkeletonList(rows = 8)
            is MarketsState.Error -> ErrorState(message = s.message, onRetry = { viewModel.retry() })
            is MarketsState.Data -> {
                val rows = viewModel.visibleMarkets()
                if (rows.isEmpty()) {
                    ErrorState(message = stringResource(R.string.discover_none), onRetry = null)
                } else {
                    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
                        items(rows, key = { it.id }) { market ->
                            MarketRow(market)
                        }
                        item {
                            Text(
                                text = cachedLabel(s.cachedAtMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun cachedLabel(atMs: Long?): String {
    if (atMs == null) return stringResource(R.string.discover_source)
    return stringResource(R.string.discover_cached, Format.relativeTime(atMs))
}

@Composable
private fun MarketRow(market: com.novavault.wallet.core.network.model.CoinMarket) {
    NovaCard(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        contentPadding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = market.marketCapRank?.toString() ?: "-",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(26.dp),
            )
            TokenAvatar(symbol = market.symbol, glyph = market.symbol.take(2), size = 38.dp, imageUrl = market.imageUrl)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1.1f)) {
                Text(market.symbol, style = MaterialTheme.typography.titleMedium)
                Text(market.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Column(Modifier.weight(1.4f), horizontalAlignment = Alignment.End) {
                market.priceUsd?.let { price ->
                    Text(
                        "$" + String.format(Locale.US, "%,.2f", price),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                market.change24hPercent?.let { change ->
                    val positive = change >= 0
                    Text(
                        (if (positive) "+" else "") + String.format(Locale.US, "%.2f%%", change),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (positive) NovaColors.Mint400 else NovaColors.Red400,
                    )
                }
            }
        }
        if (market.sparkline.size >= 2) {
            Spacer(Modifier.height(8.dp))
            NovaLineChart(
                points = market.sparkline.map { it.toFloat() },
                lineColor = if ((market.change24hPercent ?: 0.0) >= 0) NovaColors.Mint400 else NovaColors.Red400,
                fillTopColor = if ((market.change24hPercent ?: 0.0) >= 0) NovaColors.Mint400.copy(alpha = 0.35f) else NovaColors.Red400.copy(alpha = 0.35f),
                modifier = Modifier.height(64.dp).fillMaxWidth(),
            )
        }
    }
}
