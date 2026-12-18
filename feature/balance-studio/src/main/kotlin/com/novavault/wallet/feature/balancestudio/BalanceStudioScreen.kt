package com.novavault.wallet.feature.balancestudio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.database.model.CatalogToken
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.BannerSeverity
import com.novavault.wallet.core.ui.components.DemoPortfolioCard
import com.novavault.wallet.core.ui.components.IdentityPill
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.NovaChip
import com.novavault.wallet.core.ui.components.NovaSearchField
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.SecondaryButton
import com.novavault.wallet.core.ui.components.SkeletonList
import com.novavault.wallet.core.ui.components.SourceBadge
import com.novavault.wallet.core.ui.components.TokenAvatar
import com.novavault.wallet.core.ui.components.WarningBanner

/** Bottom space the floating bottom navigation bar needs below content. */
internal val StudioBottomBarSpace = 104.dp

@Composable
fun BalanceStudioScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BalanceStudioViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    var showAddAsset by remember { mutableStateOf(false) }
    var showNewProfile by remember { mutableStateOf(false) }
    var renameProfileId by remember { mutableStateOf<Long?>(null) }
    var deleteProfileId by remember { mutableStateOf<Long?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(UiR.drawable.ic_arrow_back), contentDescription = stringResource(R.string.btn_back))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.studio_title), style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(R.string.studio_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        WarningBanner(
            severity = BannerSeverity.WARNING,
            title = stringResource(R.string.studio_warning_title),
            message = stringResource(R.string.studio_warning_body),
        )
        Spacer(Modifier.height(12.dp))

        if (state.loading) {
            SkeletonList(rows = 4)
            Spacer(Modifier.height(StudioBottomBarSpace))
            return@Column
        }

        // ----- portfolio profiles: switch, create, rename, delete -----
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            state.profiles.forEach { chip ->
                NovaChip(
                    label = chip.name,
                    selected = chip.isActive,
                    onClick = { viewModel.switchProfile(chip.id) },
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showNewProfile = true }) {
                Icon(painterResource(UiR.drawable.ic_plus), contentDescription = stringResource(R.string.studio_new_profile))
            }
        }
        state.activeProfileId?.let { activeId ->
            val activeName = state.profiles.firstOrNull { it.id == activeId }?.name.orEmpty()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                Text(
                    stringResource(R.string.studio_active_profile, activeName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { renameProfileId = activeId }) {
                    Icon(painterResource(UiR.drawable.ic_edit), contentDescription = stringResource(R.string.studio_rename))
                }
                IconButton(onClick = { deleteProfileId = activeId }) {
                    Icon(
                        painterResource(UiR.drawable.ic_trash),
                        contentDescription = stringResource(R.string.studio_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        DemoPortfolioCard(
            title = stringResource(R.string.studio_preview_title),
            amountText = state.stagedTotalText ?: "$0.00",
            subText = stringResource(R.string.studio_preview_sub, state.persistedTotalText ?: "$0.00"),
        )
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.staged, key = { it.tokenId }) { asset ->
                StagedAssetCard(
                    asset = asset,
                    amountError = state.amountError,
                    onAmountChange = { viewModel.updateAmount(asset.tokenId, it) },
                    onPriceChange = { viewModel.updatePrice(asset.tokenId, it) },
                    onRemove = { viewModel.removeAsset(asset.tokenId) },
                    onToggleVisible = { viewModel.setAssetEnabled(asset.tokenId, !asset.enabled) },
                    onMoveUp = { viewModel.moveAsset(asset.tokenId, up = true) },
                    onMoveDown = { viewModel.moveAsset(asset.tokenId, up = false) },
                )
            }
            item {
                SecondaryButton(
                    text = stringResource(R.string.studio_add_asset),
                    onClick = { showAddAsset = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
            }
            // keep content above the floating bottom bar
            item { Spacer(Modifier.height(StudioBottomBarSpace - 60.dp)) }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                text = stringResource(R.string.studio_apply),
                onClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    viewModel.apply()
                },
                enabled = state.dirty && !state.applying,
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = stringResource(R.string.studio_reset),
                onClick = { viewModel.resetProfile() },
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = stringResource(R.string.studio_discard),
                onClick = { viewModel.discard() },
                enabled = state.dirty,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(StudioBottomBarSpace))
    }

    if (showAddAsset) {
        CatalogPickerDialog(
            state = state.catalog,
            onDismiss = { showAddAsset = false },
            onQueryChange = viewModel::catalogSetQuery,
            onStablecoinsOnly = viewModel::catalogSetStablecoinsOnly,
            onLoadMore = { viewModel.loadCatalogPage(reset = false) },
            onRefresh = viewModel::refreshCatalog,
            onPick = { token ->
                viewModel.addCatalogToken(token)
                showAddAsset = false
            },
        )
    }

    if (showNewProfile) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewProfile = false },
            title = { Text(stringResource(R.string.studio_new_profile)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.studio_profile_name)) },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createProfile(name.ifBlank { "Demo profile" })
                        showNewProfile = false
                    },
                ) { Text(stringResource(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewProfile = false }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }

    renameProfileId?.let { id ->
        var name by remember(id) { mutableStateOf(state.profiles.firstOrNull { it.id == id }?.name.orEmpty()) }
        AlertDialog(
            onDismissRequest = { renameProfileId = null },
            title = { Text(stringResource(R.string.studio_rename)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.studio_profile_name)) },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.renameProfile(id, name)
                        renameProfileId = null
                    },
                ) { Text(stringResource(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { renameProfileId = null }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }

    deleteProfileId?.let { id ->
        val name = state.profiles.firstOrNull { it.id == id }?.name.orEmpty()
        AlertDialog(
            onDismissRequest = { deleteProfileId = null },
            icon = { Icon(painterResource(UiR.drawable.ic_trash), contentDescription = null) },
            title = { Text(stringResource(R.string.studio_delete_confirm_title)) },
            text = {
                Text(stringResource(R.string.studio_delete_confirm_body, name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteProfile(id)
                        deleteProfileId = null
                    },
                ) {
                    Text(
                        stringResource(R.string.studio_delete),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteProfileId = null }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }
}

@Composable
private fun StagedAssetCard(
    asset: StagedAsset,
    amountError: Boolean,
    onAmountChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onRemove: () -> Unit,
    onToggleVisible: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    NovaCard(contentPadding = 14.dp) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokenAvatar(symbol = asset.symbol, glyph = asset.glyph, size = 36.dp, imageUrl = asset.logoUrl)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(asset.symbol, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(6.dp))
                        SourceBadge(DataSource.SIMULATED)
                    }
                    Text(
                        if (asset.isRealToken) stringResource(R.string.studio_real_token_sub) else stringResource(R.string.studio_fictional_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        painterResource(if (asset.enabled) UiR.drawable.ic_eye else UiR.drawable.ic_eye_off),
                        contentDescription = stringResource(
                            if (asset.enabled) R.string.studio_hide_from_home else R.string.studio_show_on_home,
                        ),
                        tint = if (asset.enabled) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
                Column {
                    IconButton(onClick = onMoveUp, modifier = Modifier.size(32.dp)) {
                        Icon(
                            painterResource(UiR.drawable.ic_chevron_down),
                            contentDescription = stringResource(R.string.studio_move_up),
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(180f),
                        )
                    }
                    IconButton(onClick = onMoveDown, modifier = Modifier.size(32.dp)) {
                        Icon(
                            painterResource(UiR.drawable.ic_chevron_down),
                            contentDescription = stringResource(R.string.studio_move_down),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(onClick = onRemove) {
                    Icon(painterResource(UiR.drawable.ic_trash), contentDescription = stringResource(R.string.studio_remove))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = asset.amountText,
                    onValueChange = onAmountChange,
                    label = { Text(stringResource(R.string.studio_amount)) },
                    singleLine = true,
                    isError = amountError,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = asset.priceText,
                    onValueChange = onPriceChange,
                    label = {
                        Text(
                            if (asset.priceIsReference) {
                                stringResource(R.string.studio_price_reference)
                            } else {
                                stringResource(R.string.studio_price)
                            },
                        )
                    },
                    supportingText = {
                        if (asset.priceIsReference) {
                            Text(
                                stringResource(R.string.studio_price_reference_hint),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Full-screen-ish catalog picker over REAL TRON Mainnet token identities. */
@Composable
internal fun CatalogPickerDialog(
    state: CatalogUiState,
    onDismiss: () -> Unit,
    onQueryChange: (String) -> Unit,
    onStablecoinsOnly: (Boolean) -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onPick: (CatalogToken) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Column { Text(stringResource(R.string.studio_pick_asset)) } },
        text = {
            Column {
                Text(
                    stringResource(R.string.studio_catalog_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovaChip(
                        label = stringResource(R.string.studio_category_all),
                        selected = !state.stablecoinsOnly,
                        onClick = { onStablecoinsOnly(false) },
                    )
                    NovaChip(
                        label = stringResource(R.string.studio_category_stablecoins),
                        selected = state.stablecoinsOnly,
                        onClick = { onStablecoinsOnly(true) },
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onRefresh, enabled = !state.refreshing) {
                        Icon(
                            painterResource(UiR.drawable.ic_refresh),
                            contentDescription = stringResource(R.string.studio_catalog_refresh),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                NovaSearchField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = stringResource(R.string.studio_search_tokens),
                )
                state.error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(8.dp))

                if (state.loading && state.entries.isEmpty()) {
                    SkeletonList(rows = 6)
                } else if (state.entries.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(12.dp))
                        Icon(
                            painterResource(UiR.drawable.ic_search),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.studio_catalog_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(state.entries, key = { it.contract }) { token ->
                            CatalogRow(token = token, onClick = { onPick(token) })
                        }
                        if (state.canLoadMore) {
                            item {
                                SecondaryButton(
                                    text = stringResource(R.string.studio_load_more),
                                    onClick = onLoadMore,
                                    enabled = !state.loading,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        state.lastRefreshAtMs?.let { at ->
                            item {
                                Text(
                                    stringResource(R.string.studio_catalog_updated, Format.relativeTime(at)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
        },
    )
}

@Composable
private fun CatalogRow(token: CatalogToken, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        TokenAvatar(symbol = token.symbol, glyph = token.symbol.take(2), size = 34.dp, imageUrl = token.logoUrl)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(token.symbol, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (token.stablecoin) {
                    IdentityPill(text = stringResource(R.string.studio_stablecoin), color = MaterialTheme.colorScheme.tertiary)
                }
            }
            Text(
                token.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            IdentityPill(
                text = stringResource(if (token.verified) R.string.studio_verified else R.string.studio_unverified),
                color = if (token.verified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            token.holdersCount?.let {
                Text(
                    stringResource(R.string.studio_holders, Format.compactNumber(it)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
