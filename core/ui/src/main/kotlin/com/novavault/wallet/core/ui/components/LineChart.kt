package com.novavault.wallet.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Animated area/line chart drawn with plain Canvas - no chart library, no fake data.
 * Pass a list of at least 2 price points; the reveal animation runs once per data set.
 */
@Composable
fun NovaLineChart(
    points: List<Float>,
    modifier: Modifier = Modifier,
    lineColor: Color = Color(0xFF5B8CFF),
    fillTopColor: Color = Color(0x665B8CFF),
    baseline: Boolean = false,
) {
    var progressTarget by remember(points) { mutableStateOf(0f) }
    LaunchedEffect(points) { progressTarget = 1f }
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 850),
        label = "chartReveal",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp),
    ) {
        if (points.size < 2) return@Canvas
        val n = points.size
        val minV = points.min()
        val maxV = points.max()
        val range = (maxV - minV).takeIf { it > 0f } ?: 1f
        val w = size.width
        val h = size.height * 0.86f
        val padTop = size.height * 0.07f

        fun x(i: Int) = w * i / (n - 1).toFloat()
        fun y(v: Float) = padTop + (1f - (v - minV) / range) * h

        val visible = max(2, (n * progress).toInt().coerceAtMost(n))
        val path = Path()
        for (i in 0 until visible) {
            val px = x(i)
            val py = y(points[i])
            if (i == 0) {
                path.moveTo(px, py)
            } else {
                val prevX = x(i - 1)
                val prevY = y(points[i - 1])
                val midX = (prevX + px) / 2f
                path.cubicTo(midX, prevY, midX, py, px, py)
            }
        }

        val fill = Path().apply {
            addPath(path)
            lineTo(x(visible - 1), size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            fill,
            brush = Brush.verticalGradient(
                listOf(fillTopColor, Color.Transparent),
                startY = 0f,
                endY = size.height,
            ),
        )
        drawPath(
            path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx()),
        )

        if (baseline) {
            drawLine(
                color = Color.White.copy(alpha = 0.15f),
                start = Offset(0f, size.height * 0.5f),
                end = Offset(w, size.height * 0.5f),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f)),
            )
        }
        drawCircle(lineColor, radius = 4.dp.toPx(), center = Offset(x(visible - 1), y(points[visible - 1])))
    }
}
