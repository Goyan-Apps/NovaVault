package com.novavault.wallet.feature.assets.ui.send

import com.novavault.wallet.feature.assets.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.BannerSeverity
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.WarningBanner
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SendViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val assetId: String = savedStateHandle["assetId"] ?: "tron-native"
}

/**
 * Transfers are intentionally not executable in v1.0: mainnet is never enabled,
 * and testnet transaction signing/broadcasting ships in a later version. The
 * screen documents the plan instead of pretending to work.
 */
@Composable
fun SendScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SendViewModel = hiltViewModel(),
) {
    var address by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(UiR.drawable.ic_arrow_back), contentDescription = stringResource(R.string.btn_back))
            }
            Text(stringResource(R.string.send_title), style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(16.dp))
        WarningBanner(
            severity = BannerSeverity.INFO,
            title = stringResource(R.string.send_disabled_title),
            message = stringResource(R.string.send_disabled_body),
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text(stringResource(R.string.send_address_label)) },
            singleLine = true,
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text(stringResource(R.string.send_amount_label)) },
            singleLine = true,
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = stringResource(R.string.send_disabled_cta),
            onClick = { },
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        NovaCard(contentPadding = 16.dp) {
            Column {
                InfoRow(stringResource(R.string.send_plan_1))
                Spacer(Modifier.height(8.dp))
                InfoRow(stringResource(R.string.send_plan_2))
                Spacer(Modifier.height(8.dp))
                InfoRow(stringResource(R.string.send_plan_3))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
