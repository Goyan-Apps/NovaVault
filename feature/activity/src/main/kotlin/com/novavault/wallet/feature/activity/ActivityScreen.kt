package com.novavault.wallet.feature.activity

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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.model.TxDirection
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.EmptyState
import com.novavault.wallet.core.ui.components.ErrorState
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.SkeletonList
import com.novavault.wallet.core.ui.components.SourceBadge
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.ui.theme.NovaColors

@Composable
fun ActivityScreen(
    modifier: Modifier = Modifier,
    viewModel: ActivityViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier = modifier.fillMaxSize()) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.activity_title), style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(R.string.activity_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { viewModel.refresh() }) {
                Icon(painterResource(UiR.drawable.ic_refresh), contentDescription = stringResource(R.string.activity_refresh))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.padding(horizontal = 20.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            ActivityUiState.Filter.entries.forEach { filter ->
                val selected = state.filter == filter
                Text(
                    text = filter.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { viewModel.setFilter(filter) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            state.loading -> SkeletonList(rows = 6)
            state.error != null && state.txs.isEmpty() -> ErrorState(
                message = state.error ?: "Network data unavailable.",
                onRetry = { viewModel.refresh() },
            )
            state.txs.isEmpty() -> EmptyState(
                iconRes = UiR.drawable.ic_pulse,
                title = stringResource(R.string.activity_empty_title),
                message = stringResource(R.string.activity_empty_body),
            )
            else -> LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
                items(state.txs, key = { it.id }) { tx ->
                    NovaCard(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        contentPadding = 14.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(
                                    when (tx.direction) {
                                        TxDirection.IN -> UiR.drawable.ic_arrow_in
                                        TxDirection.OUT -> UiR.drawable.ic_arrow_out
                                        TxDirection.OTHER -> UiR.drawable.ic_globe
                                    },
                                ),
                                contentDescription = null,
                                tint = when (tx.direction) {
                                    TxDirection.IN -> NovaColors.Mint400
                                    TxDirection.OUT -> NovaColors.Azure400
                                    TxDirection.OTHER -> NovaColors.UnavailableTint
                                },
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${tx.kindText} - ${tx.statusText}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    Format.shortAddress(tx.counterparty ?: "", 5, 5),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                                Text(
                                    tx.amountText?.let { "${if (tx.direction == TxDirection.IN) "+" else "-"}$it ${tx.assetSymbol}" } ?: "-",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(Format.relativeTime(tx.timestampMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                SourceBadge(DataSource.VERIFIED)
                            }
                        }
                    }
                }
                item {
                    Text(
                        stringResource(R.string.activity_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}
