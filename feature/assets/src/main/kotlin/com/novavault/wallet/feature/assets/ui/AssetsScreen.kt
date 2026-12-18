package com.novavault.wallet.feature.assets.ui

import com.novavault.wallet.feature.assets.R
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.feature.assets.data.AssetsUiState
import com.novavault.wallet.feature.assets.data.AssetRowUi
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.EmptyState
import com.novavault.wallet.core.ui.components.ErrorState
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.NovaSearchField
import com.novavault.wallet.core.ui.components.ScreenHeader
import com.novavault.wallet.core.ui.components.SkeletonList
import com.novavault.wallet.core.ui.components.SourceBadge
import com.novavault.wallet.core.ui.components.TokenAvatar

@Composable
fun AssetsScreen(
    onBack: () -> Unit,
    onOpenAsset: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: com.novavault.wallet.feature.assets.data.AssetsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        ScreenHeader(
            title = stringResource(R.string.assets_title),
            onBack = onBack,
        )
        NovaSearchField(
            value = state.query,
            onValueChange = { viewModel.setQuery(it) },
            placeholder = stringResource(UiR.string.label_search_assets),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        when {
            state.loading -> SkeletonList(rows = 6, modifier = Modifier.padding(top = 8.dp))
            state.rows.isEmpty() && state.error != null -> ErrorState(
                message = state.error ?: "Could not load assets.",
                onRetry = { viewModel.refresh() },
            )
            state.rows.isEmpty() -> EmptyState(
                iconRes = UiR.drawable.ic_search,
                title = stringResource(R.string.assets_none_title),
                message = stringResource(R.string.assets_none_body),
            )
            else -> LazyColumn {
                items(state.rows, key = { it.assetId + if (it.isDemo) "-demo" else "" }) { row ->
                    AssetRowItem(row, onClick = { onOpenAsset(row.assetId) })
                }
                item {
                    Text(
                        stringResource(R.string.assets_indicators_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
                item {
                    Text(
                        stringResource(R.string.assets_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AssetRowItem(row: AssetRowUi, onClick: () -> Unit) {
    NovaCard(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        onClick = onClick,
        contentPadding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TokenAvatar(symbol = row.symbol, glyph = row.glyph, size = 40.dp, imageUrl = row.logoUrl)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(row.symbol, style = MaterialTheme.typography.titleMedium)
                Text(row.subText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                Text(row.amountText, style = MaterialTheme.typography.titleMedium)
                SourceBadge(row.source)
            }
        }
    }
}
