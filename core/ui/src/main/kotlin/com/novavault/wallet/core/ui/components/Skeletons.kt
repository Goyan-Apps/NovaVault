package com.novavault.wallet.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

/** Subtle shimmer used for skeleton loading states. */
fun Modifier.novaShimmer(): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmerAlpha",
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    this
        .clip(RoundedCornerShape(10.dp))
        .background(
            Brush.linearGradient(
                colors = listOf(base.copy(alpha = alpha), base.copy(alpha = alpha * 0.55f)),
                start = Offset.Zero,
                end = Offset(600f, 200f),
            ),
        )
}

@Composable
fun SkeletonAssetRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).novaShimmer())
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth(0.45f).height(14.dp).novaShimmer())
            Box(Modifier.fillMaxWidth(0.25f).height(10.dp).novaShimmer())
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
            Box(Modifier.width(70.dp).height(14.dp).novaShimmer())
            Box(Modifier.width(44.dp).height(10.dp).novaShimmer())
        }
    }
}

@Composable
fun SkeletonList(rows: Int = 6, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        repeat(rows) { SkeletonAssetRow() }
    }
}

@Composable
fun SkeletonCard(height: Int = 120, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(height.dp)
            .clip(RoundedCornerShape(18.dp))
            .novaShimmer(),
    )
}
