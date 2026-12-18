package com.novavault.wallet.feature.wallet.ui.wallets

import com.novavault.wallet.feature.wallet.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.CircleIconButton
import com.novavault.wallet.core.ui.components.EmptyState
import com.novavault.wallet.core.ui.components.ScreenHeader
import com.novavault.wallet.core.ui.components.SecondaryButton
import com.novavault.wallet.core.database.data.WalletProfileUi
import com.novavault.wallet.core.ui.theme.NovaColors

/**
 * Trust-style wallet manager: gray wallet cards with a shield avatar and a
 * three-dot menu, "Multi-coin wallets" section label, and bottom action pills.
 */
@Composable
fun WalletsScreen(
    onBack: () -> Unit,
    onCreateWallet: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WalletsViewModel = hiltViewModel(),
) {
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    var renameTarget by remember { mutableStateOf<WalletProfileUi?>(null) }
    var deleteTarget by remember { mutableStateOf<WalletProfileUi?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        ScreenHeader(
            title = stringResource(R.string.wallets_title),
            onBack = onBack,
            rightAction = {
                Icon(
                    painterResource(UiR.drawable.ic_gear),
                    contentDescription = stringResource(R.string.wallets_settings),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSettings),
                )
            },
        )

        if (wallets.isEmpty()) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                EmptyState(
                    iconRes = UiR.drawable.ic_wallet,
                    title = stringResource(R.string.wallets_empty_title),
                    message = stringResource(R.string.wallets_empty_body),
                    actionLabel = stringResource(R.string.wallets_create),
                    onAction = onCreateWallet,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 16.dp, vertical = 8.dp,
                ),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.wallets_multi_coin_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                items(wallets, key = { it.id }) { wallet ->
                    WalletCard(
                        wallet = wallet,
                        onActivate = { viewModel.activate(wallet.id) },
                        onRename = { renameTarget = wallet },
                        onDelete = { deleteTarget = wallet },
                        onAddAccount = { viewModel.addAccount(wallet.id) },
                    )
                }
            }
        }

        // ---------- bottom action pills ----------
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SecondaryButton(
                text = stringResource(R.string.wallets_add_wallet),
                onClick = onCreateWallet,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = stringResource(R.string.wallets_backup_education),
                onClick = onOpenBackup,
                modifier = Modifier.fillMaxWidth(),
                leading = {
                    Icon(
                        painterResource(UiR.drawable.ic_shield),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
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

@Composable
private fun WalletCard(
    wallet: WalletProfileUi,
    onActivate: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onAddAccount: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onActivate)
            .padding(12.dp),
    ) {
        // shield avatar with a blue warning dot when the phrase is not backed up
        Box {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(UiR.drawable.ic_shield),
                    contentDescription = null,
                    tint = NovaColors.TrustBlue,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (!wallet.backedUp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(NovaColors.TrustBlue),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    wallet.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                if (wallet.isActive) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.wallets_active),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            wallet.accounts.firstOrNull()?.let { account ->
                Text(
                    com.novavault.wallet.core.common.util.Format.shortAddress(account.address),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box {
            Icon(
                painterResource(UiR.drawable.ic_list),
                contentDescription = stringResource(R.string.wallets_menu),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { menuOpen = true }
                    .padding(6.dp)
                    .size(22.dp),
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.wallets_add_account)) },
                    onClick = {
                        menuOpen = false
                        onAddAccount()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.wallets_rename)) },
                    onClick = {
                        menuOpen = false
                        onRename()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.wallets_delete), color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}
