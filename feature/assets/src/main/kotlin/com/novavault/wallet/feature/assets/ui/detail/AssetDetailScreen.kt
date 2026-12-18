package com.novavault.wallet.feature.assets.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.DemoPortfolioCard
import com.novavault.wallet.core.ui.components.EmptyState
import com.novavault.wallet.core.ui.components.IdentityPill
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.SourceBadge
import com.novavault.wallet.core.ui.components.StatusPill
import com.novavault.wallet.core.ui.components.TokenAvatar
import com.novavault.wallet.core.ui.components.WarningBanner
import com.novavault.wallet.feature.assets.R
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

        // ---- identity card ----
        NovaCard(contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokenAvatar(
                    symbol = state.symbol.ifBlank { "?" },
                    glyph = state.glyph,
                    size = 48.dp,
                    imageUrl = state.logoUrl,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            state.symbol.ifBlank { "..." },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (state.isDemo) {
                            SourceBadge(DataSource.SIMULATED)
                        }
                    }
                    Text(
                        state.name.ifBlank { "-" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            IdentityRow(
                network = state.networkLabel,
                contract = state.contractAddress,
                decimals = state.decimals,
                isNative = state.isNative,
                verifiedToken = state.isVerifiedToken,
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---- verified blockchain balance ----
        val verifiedBalance = state.verifiedBalance
        if (verifiedBalance != null) {
            NovaCard(contentPadding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.asset_verified_balance),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(
                        label = state.networkLabel,
                        isReachable = true,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (verifiedBalance.decimalsKnown) {
                        Format.amount(verifiedBalance.normalizedAmount)
                    } else {
                        verifiedBalance.rawAmount
                    },
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (verifiedBalance.decimalsKnown) {
                        state.symbol
                    } else {
                        stringResource(R.string.asset_raw_amount_note)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.priceRefUsd?.let { price ->
                    if (verifiedBalance.decimalsKnown) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(
                                R.string.asset_price_reference,
                                Format.usd(verifiedBalance.normalizedAmount.multiply(BigDecimal.valueOf(price))),
                                Format.price(price),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else if (!state.isDemo) {
            NovaCard(contentPadding = 18.dp) {
                Text(
                    stringResource(R.string.asset_unavailable),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.asset_unavailable_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ---- simulated demo value (strictly separated) ----
        val demoAsset = state.demoAsset
        if (demoAsset != null) {
            Spacer(Modifier.height(12.dp))
            DemoPortfolioCard(
                title = stringResource(R.string.asset_demo_balance),
                amountText = Format.amount(demoAsset.amount),
                subText = stringResource(R.string.asset_demo_balance_sub),
            )
        }

        if (!state.isDemo) {
            Spacer(Modifier.height(16.dp))
            if (state.isMainnet) {
                WarningBanner(
                    severity = com.novavault.wallet.core.ui.components.BannerSeverity.WARNING,
                    title = stringResource(R.string.asset_mainnet_ro_title),
                    message = stringResource(R.string.asset_mainnet_ro_body),
                )
                Spacer(Modifier.height(12.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                message = state.txsError ?: stringResource(R.string.asset_no_txs_body),
            )
            else -> Column {
                for (tx in state.txs) {
                    NovaCard(
                        modifier = Modifier.padding(vertical = 4.dp),
                        contentPadding = 14.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(
                                    if (tx.direction == com.novavault.wallet.core.common.model.TxDirection.IN) {
                                        UiR.drawable.ic_arrow_in
                                    } else {
                                        UiR.drawable.ic_arrow_out
                                    },
                                ),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${tx.kindText} - ${tx.statusText}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    Format.shortAddress(tx.counterparty ?: "", 5, 5),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Text(
                                tx.amountText?.let {
                                    "${if (tx.direction == com.novavault.wallet.core.common.model.TxDirection.IN) "+" else "-"}$it ${tx.assetSymbol}"
                                } ?: "-",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(96.dp))
            }
        }
        if (state.txs.isNotEmpty()) {
            Spacer(Modifier.height(0.dp))
        } else {
            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
private fun IdentityRow(
    network: String,
    contract: String?,
    decimals: Int?,
    isNative: Boolean,
    verifiedToken: Boolean?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IdentityPill(
                text = if (isNative) {
                    stringResource(R.string.asset_identity_native)
                } else {
                    stringResource(R.string.asset_identity_trc20)
                },
                color = MaterialTheme.colorScheme.primary,
            )
            verifiedToken?.let { verified ->
                IdentityPill(
                    text = stringResource(
                        if (verified) R.string.asset_identity_verified else R.string.asset_identity_unverified,
                    ),
                    color = if (verified) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        InfoLine(stringResource(R.string.asset_network_label), network)
        contract?.let {
            InfoLine(stringResource(R.string.asset_contract_label), Format.shortAddress(it, 8, 8))
        }
        decimals?.let {
            InfoLine(stringResource(R.string.asset_decimals_label), it.toString())
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(84.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
