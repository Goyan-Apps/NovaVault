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
import com.novavault.wallet.core.common.settings.NetworkKind
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.IdentityPill
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.SecondaryButton
import com.novavault.wallet.core.ui.components.StatusPill
import com.novavault.wallet.core.ui.components.WarningBanner
import com.novavault.wallet.feature.settings.SettingsBottomBarSpace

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
        Spacer(Modifier.height(SettingsBottomBarSpace))
    }
}
