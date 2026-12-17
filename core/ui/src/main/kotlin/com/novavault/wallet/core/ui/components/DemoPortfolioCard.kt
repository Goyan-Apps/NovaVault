package com.novavault.wallet.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.ui.theme.NovaColors

/** Amber-tinted card reserved exclusively for simulated Balance Studio values. */
@Composable
fun DemoPortfolioCard(
    title: String,
    amountText: String,
    subText: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = NovaColors.Amber400.copy(alpha = 0.10f),
                    cornerRadius = CornerRadius(18.dp.toPx()),
                )
                drawRoundRect(
                    color = NovaColors.Amber400.copy(alpha = 0.4f),
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = NovaColors.Amber400,
            )
            Spacer(Modifier.weight(1f))
            SourceBadge(DataSource.SIMULATED)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            amountText,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(subText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
