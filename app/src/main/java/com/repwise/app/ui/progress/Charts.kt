package com.repwise.app.ui.progress

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.repwise.app.core.designsystem.R
import com.repwise.app.core.designsystem.RMotion

/**
 * Weekly bars. The current (last) week is drawn solid, earlier weeks muted, so "this week vs before"
 * reads at a glance. Bars grow in when the data changes.
 */
@Composable
fun WeekBars(values: List<Float>, labels: List<String>, color: Color, modifier: Modifier = Modifier, target: Float? = null, height: Dp = 120.dp, description: String) {
    val track = R.colors.surfaceAlt
    val line = R.colors.textTertiary
    val max = (values.maxOrNull() ?: 0f).coerceAtLeast(target ?: 0f).coerceAtLeast(1f)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(values) { grow.snapTo(0f); grow.animateTo(1f, tween(900, easing = RMotion.emphasized)) }
    Column(modifier.semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size.coerceAtLeast(1)
            val gap = size.width / n * 0.38f
            val bw = size.width / n - gap
            val r = CornerRadius(bw / 2, bw / 2)
            values.forEachIndexed { i, v ->
                val x = i * (bw + gap) + gap / 2
                drawRoundRect(track, Offset(x, 0f), Size(bw, size.height), r)
                // Stagger: later bars start a touch later.
                val local = ((grow.value - i * 0.04f) / (1f - (n - 1) * 0.04f)).coerceIn(0f, 1f)
                val h = size.height * (v / max) * local
                if (h > 0) drawRoundRect(if (i == values.lastIndex) color else color.copy(alpha = 0.38f), Offset(x, size.height - h), Size(bw, h), r)
            }
            target?.let {
                val y = size.height * (1 - it / max)
                drawLine(line, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceAround) {
            labels.forEach { Text(it, style = R.type.caption, color = R.colors.textTertiary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
    }
}

/** Line chart: faint dots for raw weigh-ins, a smoothed trend line that draws itself in, and a soft fill. */
@Composable
fun TrendChart(raw: List<Pair<Long, Double>>, trend: List<Pair<Long, Double>>, color: Color, modifier: Modifier = Modifier, height: Dp = 160.dp, description: String) {
    val dot = color.copy(alpha = 0.3f)
    val grid = R.colors.line
    if (raw.size < 2) return
    val draw = remember { Animatable(0f) }
    LaunchedEffect(trend) { draw.snapTo(0f); draw.animateTo(1f, tween(1200, easing = RMotion.emphasized)) }
    val minX = raw.minOf { it.first }.toFloat(); val maxX = raw.maxOf { it.first }.toFloat().coerceAtLeast(minX + 1)
    val all = raw.map { it.second } + trend.map { it.second }
    val minY = (all.min() - 0.5).toFloat(); val maxY = (all.max() + 0.5).toFloat()
    Column(modifier.semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            fun p(x: Long, y: Double) = Offset((x - minX) / (maxX - minX) * size.width, size.height - ((y.toFloat() - minY) / (maxY - minY)) * size.height)
            listOf(0f, 0.5f, 1f).forEach { f -> drawLine(grid, Offset(0f, size.height * f), Offset(size.width, size.height * f), 1f) }
            raw.forEach { drawCircle(dot, 3.dp.toPx(), p(it.first, it.second)) }
            if (trend.size > 1) {
                val path = Path().apply {
                    val first = p(trend.first().first, trend.first().second); moveTo(first.x, first.y)
                    trend.drop(1).forEach { val q = p(it.first, it.second); lineTo(q.x, q.y) }
                }
                val measure = PathMeasure().apply { setPath(path, false) }
                val partial = Path()
                measure.getSegment(0f, measure.length * draw.value, partial, true)
                val fill = Path().apply {
                    addPath(partial)
                    val end = measure.getPosition(measure.length * draw.value)
                    val start = p(trend.first().first, trend.first().second)
                    lineTo(end.x, size.height); lineTo(start.x, size.height); close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.18f), Color.Transparent)))
                drawPath(partial, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                val head = measure.getPosition(measure.length * draw.value)
                drawCircle(color, 5.dp.toPx(), head)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("%.1f".format(minY + 0.5f), style = R.type.caption, color = R.colors.textTertiary, modifier = Modifier.weight(1f))
            Text("%.1f kg".format(maxY - 0.5f), style = R.type.caption, color = R.colors.textTertiary)
        }
    }
}
