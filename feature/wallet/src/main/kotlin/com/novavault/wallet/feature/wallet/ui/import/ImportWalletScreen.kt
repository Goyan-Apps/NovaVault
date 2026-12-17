package com.novavault.wallet.feature.wallet.ui.importhand

import com.novavault.wallet.feature.wallet.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.BannerSeverity
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.WarningBanner

@Composable
fun ImportWalletScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImportWalletViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.import_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        WarningBanner(
            severity = BannerSeverity.DANGER,
            title = stringResource(R.string.import_danger_title),
            message = stringResource(R.string.import_danger_body),
        )
        Spacer(Modifier.height(16.dp))
        NovaCard(contentPadding = 4.dp) {
            OutlinedTextField(
                value = state.text,
                onValueChange = { viewModel.updateText(it) },
                placeholder = { Text(stringResource(R.string.import_hint)) },
                minLines = 4,
                maxLines = 8,
                isError = state.validationMessage != null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        state.validationMessage?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = state.dangerAcknowledged, onCheckedChange = { viewModel.setDangerAcknowledged(it) })
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.import_confirm), style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedTextField(
            value = state.name,
            onValueChange = { viewModel.updateName(it) },
            label = { Text(stringResource(R.string.import_name_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = stringResource(R.string.import_action),
            onClick = { viewModel.submit() },
            enabled = !state.importing && state.text.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.importing) {
            Spacer(Modifier.height(12.dp))
            CircularProgressIndicator(modifier = Modifier.padding(8.dp))
        }
        state.done?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.import_done, it.tronAddress),
                color = MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(12.dp))
            PrimaryButton(stringResource(R.string.btn_done), onClick = onDone, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(24.dp))
    }
}
