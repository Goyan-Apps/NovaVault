package com.novavault.wallet.feature.settings.network

import com.novavault.wallet.feature.settings.R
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.settings.ConnectedNetwork
import com.novavault.wallet.core.common.settings.NetworkCatalog
import com.novavault.wallet.core.common.settings.NetworkKind
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.IdentityPill
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.SecondaryButton
import com.novavault.wallet.core.ui.components.StatusPill
import com.novavault.wallet.core.ui.components.WarningBanner

@Composable
fun NetworkSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NetworkSettingsViewModel = hiltViewModel(),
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
            Text(stringResource(R.string.network_title), style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.network_intro_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        // ---------- connected multi-chain networks (Phase 1) ----------
        Text(stringResource(R.string.network_chains_section), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        NetworkCatalog.connected.forEach { connected ->
            ChainCard(
                connected = connected,
                selected = state.activeChainId == connected.chain.id,
                onClick = { viewModel.selectChain(connected.chain.id) },
            )
            Spacer(Modifier.height(6.dp))
        }

        // ---------- watch-only address for the selected chain ----------
        if (state.activeChainId != "tron") {
            Spacer(Modifier.height(12.dp))
            NovaCard(contentPadding = 16.dp) {
                Column {
                    Text(
                        stringResource(R.string.network_watch_section, state.activeChainId),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.network_watch_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.watchAddressDraft,
                        onValueChange = { viewModel.watchDraftChanged(it) },
                        label = { Text(stringResource(R.string.network_watch_hint)) },
                        placeholder = { Text(state.watchAddress.take(22) + stringResource(R.string.network_watch_current_suffix)) },
                        singleLine = true,
                        isError = state.watchAddressError != null,
                        supportingText = {
                            when {
                                state.watchAddressError != null -> Text(state.watchAddressError!!, color = MaterialTheme.colorScheme.error)
                                state.watchSaved -> Text(stringResource(R.string.network_watch_saved), color = MaterialTheme.colorScheme.primary)
                                state.watchAddress.isNotEmpty() -> Text(stringResource(R.string.network_watch_current, state.watchAddress), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(
                            text = stringResource(R.string.network_watch_save),
                            onClick = { viewModel.saveWatchAddress() },
                            modifier = Modifier.weight(1f),
                        )
                        if (state.watchAddress.isNotEmpty()) {
                            SecondaryButton(
                                text = stringResource(R.string.network_watch_clear),
                                onClick = { viewModel.clearWatchAddress() },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // ---------- planned roadmap (honest: not connected) ----------
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.network_roadmap_section), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        NetworkCatalog.planned.forEach { planned ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 4.dp),
            ) {
                Text(
                    "${planned.displayName} (${planned.nativeSymbol})",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                IdentityPill(
                    text = stringResource(R.string.network_planned_phase, planned.phase),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.network_endpoint_section), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        TronNetwork.presets.forEach { network ->
            val selected = state.selectedNetworkId == network.id
            NovaCard(
                modifier = Modifier.padding(vertical = 4.dp),
                onClick = { viewModel.selectNetwork(network.id) },
                contentPadding = 16.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(network.label, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(8.dp))
                            IdentityPill(
                                text = stringResource(
                                    if (network.kind == NetworkKind.MAINNET) R.string.network_read_only_badge else R.string.network_testnet_badge,
                                ),
                                color = if (network.kind == NetworkKind.MAINNET) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                },
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            network.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            network.baseUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (selected) {
                        StatusPill(label = stringResource(R.string.network_selected), isReachable = true)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.network_custom_section), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.customUrl,
            onValueChange = { viewModel.setCustomUrl(it) },
            label = { Text(stringResource(R.string.network_custom_hint)) },
            singleLine = true,
            isError = state.customUrlError != null,
            supportingText = {
                state.customUrlError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        SecondaryButton(
            text = stringResource(R.string.network_custom_save),
            onClick = { viewModel.saveCustomEndpoint() },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.network_status_section), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.network_status_active, state.activeChainId),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        NovaCard(contentPadding = 16.dp) {
            Column {
                val status = state.status
                when {
                    state.probing -> Text(stringResource(R.string.network_probing), style = MaterialTheme.typography.bodyLarge)
                    status != null -> {
                        StatusPill(
                            label = if (status.isReachable) {
                                stringResource(R.string.network_reachable)
                            } else {
                                stringResource(R.string.network_unreachable)
                            },
                            isReachable = status.isReachable,
                        )
                        Spacer(Modifier.height(8.dp))
                        status.latestBlockHeight?.let {
                            Text(stringResource(R.string.network_block, it), style = MaterialTheme.typography.bodyMedium)
                        }
                        status.latencyMs?.let {
                            Text(stringResource(R.string.network_latency, it), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    state.statusError != null -> Text(
                        state.statusError ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    else -> Text(stringResource(R.string.network_status_idle), style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    text = stringResource(R.string.network_probe_now),
                    onClick = { viewModel.probe() },
                    enabled = !state.probing,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

/** Row card for one connected network; tap selects it as the dashboard chain. */
@Composable
private fun ChainCard(
    connected: ConnectedNetwork,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NovaCard(
        onClick = onClick,
        contentPadding = 16.dp,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(connected.displayName, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    IdentityPill(
                        text = stringResource(R.string.network_read_only_badge),
                        color = MaterialTheme.colorScheme.error,
                    )
                    val chainIdHex = connected.chainIdHex
                    if (chainIdHex != null) {
                        Spacer(Modifier.width(6.dp))
                        IdentityPill(
                            text = "chain " + chainIdHex,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    connected.nativeSymbol + stringResource(R.string.network_chain_native),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    connected.rpcUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                StatusPill(label = stringResource(R.string.network_selected), isReachable = true)
            }
        }
    }
}
