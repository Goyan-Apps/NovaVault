package com.novavault.wallet.feature.wallet.ui.backup

import com.novavault.wallet.feature.wallet.R
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.pointerInput
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.BannerSeverity
import com.novavault.wallet.core.ui.components.CopyIconButton
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.WarningBanner
import com.novavault.wallet.core.ui.theme.NovaColors

@Composable
fun BackupEducationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = hiltViewModel(),
) {
    val revealed by viewModel.revealed.collectAsStateWithLifecycle()
    val active = viewModel.activeWallet
    var holdProgressTarget by remember { mutableStateOf(0f) }
    val holdProgress by animateFloatAsState(holdProgressTarget, tween(1200), label = "hold")

    LaunchedEffect(holdProgress) {
        if (holdProgress >= 0.99f) {
            holdProgressTarget = 0f
            viewModel.reveal()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.backup_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        NovaCard(contentPadding = 16.dp) {
            Column {
                Text(stringResource(R.string.backup_lesson1_title), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.backup_lesson1_body), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(12.dp))
        NovaCard(contentPadding = 16.dp) {
            Column {
                Text(stringResource(R.string.backup_lesson2_title), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.backup_lesson2_body), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(16.dp))
        WarningBanner(
            severity = BannerSeverity.DANGER,
            title = stringResource(R.string.backup_demo_warning_title),
            message = stringResource(R.string.backup_demo_warning_body),
        )
        Spacer(Modifier.height(20.dp))

        Text(
            stringResource(R.string.backup_reveal_hint, active?.name ?: ""),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))

        val words = revealed
        if (words == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                holdProgressTarget = 1f
                                try {
                                    awaitRelease()
                                } finally {
                                    holdProgressTarget = 0f
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(holdProgress.coerceIn(0f, 1f))
                        .height(64.dp)
                        .background(NovaColors.Azure400.copy(alpha = 0.25f)),
                )
                Text(
                    stringResource(R.string.backup_hold_to_reveal),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        } else {
            NovaCard(contentPadding = 16.dp) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.backup_words_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.weight(1f))
                        CopyIconButton(
                            text = words.joinToString(" "),
                            contentDescription = stringResource(R.string.create_copy_words),
                            sensitive = true,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        words.chunked(3).forEach { rowWords ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rowWords.forEachIndexed { i, w ->
                                    val base = words.chunked(3).takeWhile { r -> r !== rowWords }.sumOf { it.size }
                                    Text(
                                        "${base + i + 1}. $w",
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = stringResource(R.string.backup_mark_done),
                onClick = {
                    viewModel.markBackedUp()
                    viewModel.hide()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            com.novavault.wallet.core.ui.components.SecondaryButton(
                text = stringResource(R.string.backup_hide),
                onClick = { viewModel.hide() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(32.dp))
    }
}
