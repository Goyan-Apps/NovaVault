package com.novavault.wallet.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The standard NovaVault card container built on stable primitives:
 * clip + background + optional border/gradient + optional click.
 */
@Composable
fun NovaCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant,
    gradient: Brush? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    var m = modifier
        .clip(shape)
        .drawBehind {
            val radius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
            if (gradient != null) {
                drawRoundRect(brush = gradient, cornerRadius = radius)
            } else {
                drawRoundRect(color = containerColor, cornerRadius = radius)
                borderColor?.let {
                    drawRoundRect(color = it, cornerRadius = radius, style = Stroke(width = 1.dp.toPx()))
                }
            }
        }
    if (onClick != null) {
        m = m.clickable(onClick = onClick)
    }
    Box(m.padding(contentPadding)) { content() }
}
