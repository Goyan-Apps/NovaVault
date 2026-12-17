package com.novavault.wallet.core.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import com.novavault.wallet.core.ui.R

/**
 * Copy-to-clipboard with a confirmation dialog for sensitive content
 * (recovery phrases). Non-sensitive content copies immediately.
 */
@Composable
fun CopyIconButton(
    text: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    sensitive: Boolean = false,
    confirmTitle: String = "Copy to clipboard?",
    confirmMessage: String = "Make sure no one else can see your screen.",
) {
    val clipboard = LocalClipboardManager.current
    var showConfirm by remember { mutableStateOf(false) }

    IconButton(onClick = {
        if (sensitive) showConfirm = true else clipboard.setText(AnnotatedString(text))
    }, modifier = modifier) {
        Icon(painterResource(R.drawable.ic_copy), contentDescription = contentDescription)
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(confirmTitle) },
            text = { Text(confirmMessage) },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(text))
                    showConfirm = false
                }) { Text("Copy") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Cancel") }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
}
