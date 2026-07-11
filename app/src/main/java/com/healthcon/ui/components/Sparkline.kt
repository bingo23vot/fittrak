package com.healthcon.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Sparkline-style line chart with a soft gradient area fill underneath. Designed for short
 * series (5–30 points). If the series has < 2 points, draws nothing.
 *
 * @param values series of numeric values (chronological order).
 * @param lineBrush brush for the stroked line.
 * @param fillBrush brush for the area fill below the line (use translucent variants).
 */
@Composable
fun Sparkline(
    values: List<Float>,
    lineBrush: Brush,
    fillBrush: Brush,
    modifier: Modifier = Modifier,
) {
    if (values.size < 2) return
    val min = values.min()
    val max = values.max()
    val span = (max - min).coerceAtLeast(0.0001f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stepX = w / (values.size - 1)
        val padY = 6.dp.toPx()
        val drawH = h - padY * 2

        val linePath = Path()
        val areaPath = Path()

        values.forEachIndexed { i, v ->
            val x = stepX * i
            val ratio = (v - min) / span
            val y = padY + (drawH * (1f - ratio))
            if (i == 0) {
                linePath.moveTo(x, y)
                areaPath.moveTo(x, h)
                areaPath.lineTo(x, y)
            } else {
                // Smooth-ish cubic via mid-point control. For short sparklines a straight lineTo
                // is just as readable; using midpoint smoothing for a friendlier curve.
                val prevX = stepX * (i - 1)
                val prevRatio = (values[i - 1] - min) / span
                val prevY = padY + (drawH * (1f - prevRatio))
                val midX = (prevX + x) / 2
                linePath.cubicTo(midX, prevY, midX, y, x, y)
                areaPath.cubicTo(midX, prevY, midX, y, x, y)
            }
        }
        areaPath.lineTo(w, h)
        areaPath.close()

        drawPath(path = areaPath, brush = fillBrush)
        drawPath(
            path = linePath,
            brush = lineBrush,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Dot for the last point so the latest value reads visually.
        val lastX = w
        val lastRatio = (values.last() - min) / span
        val lastY = padY + (drawH * (1f - lastRatio))
        drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(lastX, lastY))
        drawCircle(brush = lineBrush, radius = 3.5.dp.toPx(), center = Offset(lastX, lastY))
    }
}
