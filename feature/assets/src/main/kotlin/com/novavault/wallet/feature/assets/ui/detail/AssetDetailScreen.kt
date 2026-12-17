package com.novavault.wallet.feature.assets.ui.detail

import com.novavault.wallet.feature.assets.R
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.BannerSeverity
import com.novavault.wallet.core.ui.components.DemoPortfolioCard
import com.novavault.wallet.core.ui.components.EmptyState
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.SourceBadge
import com.novavault.wallet.core.ui.components.TokenAvatar
import com.novavault.wallet.core.common.util.Format
import java.math.BigDecimal

@Composable
fun AssetDetailScreen(
    onBack: () -> Unit,
    onOpenReceive: (String) -> Unit,
    onOpenSend: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssetDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(UiR.drawable.ic_arrow_back), contentDescription = stringResource(R.string.btn_back))
            }
            Text(stringResource(R.string.asset_detail_title), style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(16.dp))

        val verifiedBalance = state.verifiedBalance
        val demoAsset = state.demoAsset
        NovaCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokenAvatar(symbol = state.symbol.ifBlank { "?" }, glyph = state.glyph, size = 48.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(state.symbol.ifBlank { "..." }, style = MaterialTheme.typography.titleLarge)
                    Text(state.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SourceBadge(state.source)
            }
            Spacer(Modifier.height(14.dp))
            when {
                verifiedBalance != null -> {
                    val b = verifiedBalance
                    Text(
                        if (b.decimalsKnown) Format.amount(b.normalizedAmount) else b.rawAmount,
                        style = MaterialTheme.typography.displayMedium,
                    )
                    Text(
                        if (b.decimalsKnown) state.symbol else "raw on-chain amount (token metadata not yet observed)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.priceRefUsd?.let { price ->
                        if (b.decimalsKnown) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                stringResource(
                                    R.string.asset_price_reference,
                                    Format.usd(b.normalizedAmount.multiply(BigDecimal.valueOf(price))),
                                    price,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                demoAsset != null -> {
                    DemoPortfolioCard(
                        title = stringResource(R.string.asset_demo_balance),
                        amountText = Format.amount(demoAsset.amount),
                        subText = stringResource(R.string.asset_demo_balance_sub),
                    )
                }
                else -> {
                    Text(stringResource(R.string.asset_unavailable), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.asset_unavailable_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (!state.isDemo) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                com.novavault.wallet.core.ui.components.SecondaryButton(
                    text = stringResource(R.string.asset_receive_label),
                    onClick = { onOpenReceive(viewModel.assetId) },
                    modifier = Modifier.weight(1f),
                )
                com.novavault.wallet.core.ui.components.SecondaryButton(
                    text = stringResource(R.string.asset_send_label),
                    onClick = { onOpenSend(viewModel.assetId) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.asset_activity), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        when {
            state.isDemo -> EmptyState(
                iconRes = UiR.drawable.ic_edit,
                title = stringResource(R.string.asset_demo_no_chain),
                message = stringResource(R.string.asset_demo_no_chain_body),
            )
            state.txs.isEmpty() && state.txsError == null -> EmptyState(
                iconRes = UiR.drawable.ic_pulse,
                title = stringResource(R.string.asset_no_txs_title),
                message = stringResource(R.string.asset_no_txs_body),
            )
            state.txs.isEmpty() -> EmptyState(
                iconRes = UiR.drawable.ic_cloud_off,
                title = stringResource(R.string.asset_no_txs_title),
                message = state.txsError ?: "No data available.",
            )
            else -> Column {
                for (tx in state.txs) {
                    NovaCard(
                        modifier = Modifier.padding(vertical = 4.dp),
                        contentPadding = 14.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(if (tx.direction == com.novavault.wallet.core.common.model.TxDirection.IN) UiR.drawable.ic_arrow_in else UiR.drawable.ic_arrow_out),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${tx.kindText} - ${tx.statusText}", style = MaterialTheme.typography.titleSmall)
                                Text(Format.shortAddress(tx.counterparty ?: "", 5, 5), style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                tx.amountText?.let { "${if (tx.direction == com.novavault.wallet.core.common.model.TxDirection.IN) "+" else "-"}$it ${tx.assetSymbol}" } ?: "-",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
