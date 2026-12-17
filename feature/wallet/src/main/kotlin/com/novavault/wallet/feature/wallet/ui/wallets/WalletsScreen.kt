package com.novavault.wallet.feature.wallet.ui.wallets

import com.novavault.wallet.feature.wallet.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.EmptyState
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.SourceBadge
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.database.data.WalletProfileUi
import com.novavault.wallet.core.ui.components.PrimaryButton

@Composable
fun WalletsScreen(
    onBack: () -> Unit,
    onCreateWallet: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WalletsViewModel = hiltViewModel(),
) {
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    var renameTarget by remember { mutableStateOf<WalletProfileUi?>(null) }
    var deleteTarget by remember { mutableStateOf<WalletProfileUi?>(null) }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(UiR.drawable.ic_arrow_back), contentDescription = stringResource(R.string.btn_back))
            }
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.wallets_title), style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(16.dp))
        if (wallets.isEmpty()) {
            EmptyState(
                iconRes = UiR.drawable.ic_wallet,
                title = stringResource(R.string.wallets_empty_title),
                message = stringResource(R.string.wallets_empty_body),
                actionLabel = stringResource(R.string.wallets_create),
                onAction = onCreateWallet,
            )
        } else {
            LazyColumn {
                items(wallets, key = { it.id }) { wallet ->
                    NovaCard(
                        modifier = Modifier.padding(vertical = 6.dp),
                        onClick = { viewModel.activate(wallet.id) },
                        contentPadding = 16.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(wallet.name, style = MaterialTheme.typography.titleLarge)
                                    if (wallet.isActive) {
                                        Spacer(Modifier.width(8.dp))
                                        SourceBadge(DataSource.VERIFIED)
                                    }
                                }
                                wallet.accounts.firstOrNull()?.let { account ->
                                    Text(
                                        Format.shortAddress(account.address),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    if (wallet.backedUp) stringResource(R.string.wallets_backed_up)
                                    else stringResource(R.string.wallets_not_backed_up),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (wallet.backedUp) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                )
                            }
                            IconButton(onClick = { viewModel.addAccount(wallet.id) }) {
                                Icon(painterResource(UiR.drawable.ic_plus), contentDescription = stringResource(R.string.wallets_add_account))
                            }
                            IconButton(onClick = { renameTarget = wallet }) {
                                Icon(painterResource(UiR.drawable.ic_edit), contentDescription = stringResource(R.string.wallets_rename))
                            }
                            IconButton(onClick = { deleteTarget = wallet }) {
                                Icon(painterResource(UiR.drawable.ic_trash), contentDescription = stringResource(R.string.wallets_delete))
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(
                        text = stringResource(R.string.wallets_create),
                        onClick = onCreateWallet,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    com.novavault.wallet.core.ui.components.SecondaryButton(
                        text = stringResource(R.string.wallets_backup_education),
                        onClick = onOpenBackup,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    renameTarget?.let { wallet ->
        var name by remember(wallet.id) { mutableStateOf(wallet.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.wallets_rename)) },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(wallet.id, name)
                    renameTarget = null
                }) { Text(stringResource(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }

    deleteTarget?.let { wallet ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.wallets_delete)) },
            text = {
                Text(
                    stringResource(R.string.wallets_delete_warning, wallet.name) +
                        "\n\n" + stringResource(R.string.wallets_delete_irreversible),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(wallet.id)
                    deleteTarget = null
                }) { Text(stringResource(R.string.btn_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }
}
