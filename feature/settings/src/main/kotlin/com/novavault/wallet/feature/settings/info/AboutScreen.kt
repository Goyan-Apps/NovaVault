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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.novavault.wallet.core.common.model.AppInfo
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.NovaCard
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AboutViewModel @Inject constructor(val appInfo: AppInfo) : ViewModel()

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AboutViewModel = hiltViewModel(),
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
            Text(stringResource(R.string.about_title), style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(16.dp))
        NovaCard(contentPadding = 16.dp) {
            Column {
                Text("NovaVault", style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.about_version, viewModel.appInfo.versionName, viewModel.appInfo.buildType),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        SecurityCardAbout(stringResource(R.string.about_disclaimer_title), stringResource(R.string.about_disclaimer_body))
        SecurityCardAbout(stringResource(R.string.about_brand_title), stringResource(R.string.about_brand_body))
        SecurityCardAbout(stringResource(R.string.about_licenses_title), stringResource(R.string.about_licenses_body))
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SecurityCardAbout(title: String, body: String) {
    NovaCard(modifier = Modifier.padding(vertical = 6.dp), contentPadding = 16.dp) {
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
