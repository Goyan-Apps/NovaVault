package com.novavault.wallet.feature.markets.swap

import com.novavault.wallet.feature.markets.R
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.SourceBadge
import com.novavault.wallet.core.ui.components.TokenAvatar
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.WarningBanner
import com.novavault.wallet.core.ui.components.BannerSeverity

@Composable
fun SwapScreen(
    modifier: Modifier = Modifier,
    viewModel: SwapViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picker by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.swap_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.swap_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))

        NovaCard(contentPadding = 16.dp) {
            TokenField(
                label = stringResource(R.string.swap_from),
                token = state.from,
                amount = state.amountText,
                onAmountChange = { viewModel.setAmount(it) },
                onPick = { picker = "from" },
                amountEditable = true,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                Icon(
                    painterResource(UiR.drawable.ic_swap),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.weight(1f))
            }
            TokenField(
                label = stringResource(R.string.swap_to),
                token = state.to,
                amount = state.quoteText ?: "",
                onAmountChange = {},
                onPick = { picker = "to" },
                amountEditable = false,
            )
        }

        Spacer(Modifier.height(12.dp))
        state.rateText?.let {
            NovaCard(contentPadding = 12.dp) {
                Text(
                    stringResource(R.string.swap_rate, state.from?.symbol ?: "", state.to?.symbol ?: "", it),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        state.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(16.dp))
        WarningBanner(
            severity = BannerSeverity.WARNING,
            title = stringResource(R.string.swap_demo_title),
            message = stringResource(R.string.swap_demo_body),
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = stringResource(R.string.swap_demo_cta),
            onClick = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }

    picker?.let { side ->
        AlertDialog(
            onDismissRequest = { picker = null },
            title = { Text(stringResource(R.string.swap_pick)) },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(state.tokens, key = { it.id }) { token ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (side == "from") viewModel.setFrom(token) else viewModel.setTo(token)
                                    picker = null
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            TokenAvatar(symbol = token.symbol, glyph = token.symbol.take(2), size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(token.symbol, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (token.isDemo) SourceBadge(DataSource.SIMULATED)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { picker = null }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }
}

@Composable
private fun TokenField(
    label: String,
    token: SwapToken?,
    amount: String,
    onAmountChange: (String) -> Unit,
    onPick: () -> Unit,
    amountEditable: Boolean,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onPick)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                TokenAvatar(symbol = token?.symbol ?: "?", glyph = token?.symbol?.take(2) ?: "?", size = 26.dp)
                Spacer(Modifier.width(6.dp))
                Text(token?.symbol ?: "Pick", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(4.dp))
                Icon(painterResource(UiR.drawable.ic_chevron_down), contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.weight(1f))
            OutlinedTextField(
                value = amount,
                onValueChange = onAmountChange,
                enabled = amountEditable,
                singleLine = true,
                modifier = Modifier.width(150.dp),
                textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}
