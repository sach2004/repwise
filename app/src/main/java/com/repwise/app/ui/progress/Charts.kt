package com.repwise.app.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.repwise.app.core.designsystem.R

/** Simple bar chart with labels under each bar and an optional target line. */
@Composable
fun WeekBars(values: List<Float>, labels: List<String>, color: Color, modifier: Modifier = Modifier, target: Float? = null, height: Dp = 120.dp, description: String) {
    val track = R.colors.surfaceAlt
    val line = R.colors.textTertiary
    val max = (values.maxOrNull() ?: 0f).coerceAtLeast(target ?: 0f).coerceAtLeast(1f)
    Column(modifier.semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size.coerceAtLeast(1)
            val gap = size.width / n * 0.35f
            val bw = size.width / n - gap
            values.forEachIndexed { i, v ->
                val x = i * (bw + gap) + gap / 2
                drawRoundRect(track, Offset(x, 0f), Size(bw, size.height), CornerRadius(6f, 6f))
                val h = size.height * (v / max)
                if (h > 0) drawRoundRect(color, Offset(x, size.height - h), Size(bw, h), CornerRadius(6f, 6f))
            }
            target?.let {
                val y = size.height * (1 - it / max)
                drawLine(line, Offset(0f, y), Offset(size.width, y), 2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            labels.forEach { Text(it, style = R.type.caption, color = R.colors.textTertiary) }
        }
    }
}

/** Line chart: faint dots for raw points, solid line for the smoothed trend. */
@Composable
fun TrendChart(raw: List<Pair<Long, Double>>, trend: List<Pair<Long, Double>>, color: Color, modifier: Modifier = Modifier, height: Dp = 160.dp, description: String) {
    val dot = color.copy(alpha = 0.3f)
    val grid = R.colors.line
    if (raw.size < 2) return
    val minX = raw.minOf { it.first }.toFloat(); val maxX = raw.maxOf { it.first }.toFloat().coerceAtLeast(minX + 1)
    val all = raw.map { it.second } + trend.map { it.second }
    val minY = (all.min() - 0.5).toFloat(); val maxY = (all.max() + 0.5).toFloat()
    Column(modifier.semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            fun p(x: Long, y: Double) = Offset((x - minX) / (maxX - minX) * size.width, size.height - ((y.toFloat() - minY) / (maxY - minY)) * size.height)
            listOf(0f, 0.5f, 1f).forEach { f -> drawLine(grid, Offset(0f, size.height * f), Offset(size.width, size.height * f), 1f) }
            raw.forEach { drawCircle(dot, 5f, p(it.first, it.second)) }
            if (trend.size > 1) {
                val path = Path().apply {
                    val first = p(trend.first().first, trend.first().second); moveTo(first.x, first.y)
                    trend.drop(1).forEach { val q = p(it.first, it.second); lineTo(q.x, q.y) }
                }
                drawPath(path, color, style = Stroke(5f, cap = StrokeCap.Round))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("%.1f".format(minY + 0.5f), style = R.type.caption, color = R.colors.textTertiary, modifier = Modifier.weight(1f))
            Text("%.1f kg".format(maxY - 0.5f), style = R.type.caption, color = R.colors.textTertiary)
        }
    }
}
