package com.novavault.wallet.feature.wallet.ui.create

import com.novavault.wallet.feature.wallet.R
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import com.novavault.wallet.core.ui.components.CopyIconButton
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.PrimaryButton
import com.novavault.wallet.core.ui.components.SecondaryButton
import com.novavault.wallet.core.ui.components.SkeletonList
import com.novavault.wallet.core.ui.components.WarningBanner

@Composable
fun CreateWalletScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CreateWalletViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.create_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))

        when (val s = state) {
            is CreateUiState.Idle -> {
                PrimaryButton(stringResource(R.string.create_begin), onClick = { viewModel.begin() })
            }
            is CreateUiState.Generating -> {
                CircularProgressIndicator(modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(16.dp))
                SkeletonList(rows = 4)
            }
            is CreateUiState.WordsReady -> {
                WarningBanner(
                    severity = BannerSeverity.DANGER,
                    title = stringResource(R.string.create_words_warning_title),
                    message = stringResource(R.string.create_words_warning_body),
                )
                Spacer(Modifier.height(16.dp))
                NovaCard(contentPadding = 16.dp) {
                    WordGrid(s.words)
                }
                Spacer(Modifier.height(8.dp))
                CopyIconButton(
                    text = s.words.joinToString(" "),
                    contentDescription = stringResource(R.string.create_copy_words),
                    sensitive = true,
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(checked = s.savedOffline, onCheckedChange = { viewModel.setSavedOffline(it) })
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.create_saved_offline), style = MaterialTheme.typography.bodyMedium)
                }
                PrimaryButton(
                    text = stringResource(R.string.create_continue),
                    onClick = { viewModel.startQuiz() },
                    enabled = s.savedOffline,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            is CreateUiState.Quiz -> {
                Text(
                    stringResource(R.string.create_quiz_step, s.step + 1, 2),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.create_quiz_pick, s.checkIndex + 1),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                for (option in s.options) {
                    val selected = s.selected == option
                    val isCorrect = s.solved && selected
                    SecondaryButton(
                        text = option,
                        onClick = { viewModel.selectOption(option) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    )
                    if (isCorrect) {
                        Text(
                            stringResource(R.string.create_quiz_correct),
                            color = MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    if (selected && !s.solved) {
                        Text(
                            stringResource(R.string.create_quiz_wrong),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = stringResource(R.string.create_quiz_next),
                    onClick = { viewModel.nextQuizStep() },
                    enabled = s.solved,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            is CreateUiState.Naming -> {
                OutlinedTextField(
                    value = s.name,
                    onValueChange = { viewModel.setName(it) },
                    label = { Text(stringResource(R.string.create_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = stringResource(R.string.create_finish),
                    onClick = { viewModel.confirm() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = stringResource(R.string.btn_back),
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            is CreateUiState.Done -> {
                Text(
                    stringResource(R.string.create_done_title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.create_done_address, s.wallet.tronAddress),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = stringResource(R.string.create_done_open),
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            is CreateUiState.Error -> {
                WarningBanner(
                    severity = BannerSeverity.DANGER,
                    title = stringResource(R.string.create_error_title),
                    message = s.message,
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(stringResource(R.string.btn_retry), onClick = onBack)
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun WordGrid(words: List<String>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        words.withIndex().chunked(3).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { (index, word) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = (index + 1).toString() + ".",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = word, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
