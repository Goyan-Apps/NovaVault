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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.DemoPortfolioCard
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.SecondaryButton
import com.novavault.wallet.core.ui.components.SkeletonList
import com.novavault.wallet.core.ui.components.SourceBadge
import com.novavault.wallet.core.ui.components.TokenAvatar
import com.novavault.wallet.core.ui.components.WarningBanner
import com.novavault.wallet.feature.balancestudio.logic.DemoAssetCatalog

@Composable
fun BalanceStudioScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BalanceStudioViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var showAddAsset by remember { mutableStateOf(false) }
    var showNewProfile by remember { mutableStateOf(false) }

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
            severity = com.novavault.wallet.core.ui.components.BannerSeverity.WARNING,
            title = stringResource(R.string.studio_warning_title),
            message = stringResource(R.string.studio_warning_body),
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            state.profiles.forEach { chip ->
                val selected = chip.isActive
                Text(
                    text = chip.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { viewModel.switchProfile(chip.id) }
                        .background(
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(999.dp),
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            IconButton(onClick = { showNewProfile = true }) {
                Icon(painterResource(UiR.drawable.ic_plus), contentDescription = stringResource(R.string.studio_new_profile))
            }
        }
        Spacer(Modifier.height(12.dp))

        if (state.loading) {
            SkeletonList(rows = 4)
        } else {
            DemoPortfolioCard(
                title = stringResource(R.string.studio_preview_title),
                amountText = state.stagedTotalText ?: "$0.00",
                subText = stringResource(R.string.studio_preview_sub, state.persistedTotalText ?: "$0.00"),
            )
            Spacer(Modifier.height(12.dp))

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.staged, key = { it.symbol }) { asset ->
                    NovaCard(contentPadding = 14.dp) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TokenAvatar(symbol = asset.symbol, glyph = asset.glyph, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(asset.symbol, style = MaterialTheme.typography.titleMedium)
                                    Text(asset.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                SourceBadge(com.novavault.wallet.core.common.model.DataSource.SIMULATED)
                                IconButton(onClick = { viewModel.removeAsset(asset.symbol) }) {
                                    Icon(painterResource(UiR.drawable.ic_trash), contentDescription = stringResource(R.string.studio_remove))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = asset.amountText,
                                    onValueChange = { viewModel.updateAmount(asset.symbol, it) },
                                    label = { Text(stringResource(R.string.studio_amount)) },
                                    singleLine = true,
                                    isError = state.amountError && !asset.name.endsWith("(fictional)"),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = asset.priceText,
                                    onValueChange = { viewModel.updatePrice(asset.symbol, it) },
                                    label = { Text(stringResource(R.string.studio_price)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                item {
                    SecondaryButton(
                        text = stringResource(R.string.studio_add_asset),
                        onClick = { showAddAsset = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = stringResource(R.string.studio_apply),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showAddAsset) {
        AlertDialog(
            onDismissRequest = { showAddAsset = false },
            title = { Text(stringResource(R.string.studio_pick_asset)) },
            text = {
                Column {
                    Text(stringResource(R.string.studio_catalog_note), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    DemoAssetCatalog.presets.forEach { preset ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.addAsset(preset)
                                    showAddAsset = false
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            TokenAvatar(symbol = preset.symbol, glyph = preset.glyph, size = 32.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(preset.symbol, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            SourceBadge(com.novavault.wallet.core.common.model.DataSource.SIMULATED)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddAsset = false }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }

    if (showNewProfile) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewProfile = false },
            title = { Text(stringResource(R.string.studio_new_profile)) },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createProfile(name.ifBlank { "Demo profile" })
                    showNewProfile = false
                }) { Text(stringResource(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewProfile = false }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }
}

