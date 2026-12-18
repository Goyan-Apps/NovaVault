package com.novavault.wallet.feature.iconstudio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.WarningBanner
import com.novavault.wallet.feature.iconstudio.logic.IconAliasRegistry
import com.novavault.wallet.feature.iconstudio.logic.IconOption

@Composable
fun IconStudioScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IconStudioViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options = viewModel.options

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp)) {
            IconButton(onClick = onBack) {
                Icon(painterResource(UiR.drawable.ic_arrow_back), contentDescription = stringResource(R.string.btn_back))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.icon_studio_title), style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(R.string.icon_studio_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        WarningBanner(
            severity = com.novavault.wallet.core.ui.components.BannerSeverity.INFO,
            title = stringResource(R.string.icon_studio_original_title),
            message = stringResource(R.string.icon_studio_original_body),
        )
        Spacer(Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(options, key = { it.key }) { option ->
                IconVariantCard(
                    option = option,
                    selected = state.selectedKey == option.key,
                    onClick = { if (!state.applying) viewModel.apply(option) },
                )
            }
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            PrimaryButton(
                text = stringResource(R.string.icon_studio_restore),
                onClick = { viewModel.restoreDefault() },
                enabled = state.selectedKey != IconAliasRegistry.DEFAULT_KEY && !state.applying,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            NovaCard(contentPadding = 14.dp) {
                Text(
                    stringResource(R.string.icon_studio_custom_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun IconVariantCard(option: IconOption, selected: Boolean, onClick: () -> Unit) {
    val bg = Color(option.previewBg)
    val accent = Color(option.previewAccent)
    val fgRes = previewResFor(option.previewFgResName)
    NovaCard(
        onClick = onClick,
        contentPadding = 0.dp,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                if (fgRes != null) {
                    Image(painterResource(fgRes), contentDescription = option.label, modifier = Modifier.size(72.dp))
                } else {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(option.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                option.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
            if (selected) {
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.icon_studio_current), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun previewResFor(name: String): Int? = when (name) {
    "ic_launcher_fg_default" -> com.novavault.wallet.feature.iconstudio.R.drawable.ic_launcher_fg_default
    "ic_launcher_fg_light" -> com.novavault.wallet.feature.iconstudio.R.drawable.ic_launcher_fg_light
    "ic_launcher_fg_blue" -> com.novavault.wallet.feature.iconstudio.R.drawable.ic_launcher_fg_blue
    "ic_launcher_fg_purple" -> com.novavault.wallet.feature.iconstudio.R.drawable.ic_launcher_fg_purple
    "ic_launcher_fg_gold" -> com.novavault.wallet.feature.iconstudio.R.drawable.ic_launcher_fg_gold
    "ic_launcher_fg_minimal" -> com.novavault.wallet.feature.iconstudio.R.drawable.ic_launcher_fg_minimal
    "ic_launcher_fg_nova_shield" -> com.novavault.wallet.feature.iconstudio.R.drawable.ic_launcher_fg_nova_shield
    "ic_launcher_fg_onyx" -> com.novavault.wallet.feature.iconstudio.R.drawable.ic_launcher_fg_onyx
    "ic_launcher_fg_trust" -> com.novavault.wallet.feature.iconstudio.R.drawable.ic_launcher_fg_trust
    else -> null
}
