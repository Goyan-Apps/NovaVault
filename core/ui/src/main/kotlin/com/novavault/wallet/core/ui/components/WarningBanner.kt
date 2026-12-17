package com.novavault.wallet.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.novavault.wallet.core.ui.R
import com.novavault.wallet.core.ui.theme.NovaColors

enum class BannerSeverity { INFO, WARNING, DANGER }

/** Security and provenance messaging. DANGER is reserved for seed-phrase safety copy. */
@Composable
fun WarningBanner(
    severity: BannerSeverity,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    val tint = when (severity) {
        BannerSeverity.INFO -> NovaColors.Azure400
        BannerSeverity.WARNING -> NovaColors.Amber400
        BannerSeverity.DANGER -> NovaColors.Red400
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painterResource(R.drawable.ic_alert),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tint)
            Spacer(Modifier.padding(top = 3.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
