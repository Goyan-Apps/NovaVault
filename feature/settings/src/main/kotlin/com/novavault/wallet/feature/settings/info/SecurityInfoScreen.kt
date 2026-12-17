package com.novavault.wallet.feature.settings.info

import com.novavault.wallet.feature.settings.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.NovaCard

@Composable
fun SecurityInfoScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            Text(stringResource(R.string.security_title), style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(16.dp))
        SecurityCard(stringResource(R.string.security_storage_title), stringResource(R.string.security_storage_body))
        SecurityCard(stringResource(R.string.security_network_title), stringResource(R.string.security_network_body))
        SecurityCard(stringResource(R.string.security_logging_title), stringResource(R.string.security_logging_body))
        SecurityCard(stringResource(R.string.security_backups_title), stringResource(R.string.security_backups_body))
        SecurityCard(stringResource(R.string.security_limits_title), stringResource(R.string.security_limits_body))
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SecurityCard(title: String, body: String) {
    NovaCard(modifier = Modifier.padding(vertical = 6.dp), contentPadding = 16.dp) {
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
