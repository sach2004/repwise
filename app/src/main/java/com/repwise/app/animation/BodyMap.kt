package com.repwise.app.animation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.repwise.app.core.designsystem.R
import com.repwise.app.core.designsystem.Spacing
import com.repwise.app.domain.model.Muscle

/**
 * Minimal anatomical map: front and back silhouettes built from simple shapes, with primary
 * muscles in the accent colour and secondary muscles in a lighter tint.
 */
@Composable
fun BodyMap(primary: List<Muscle>, secondary: List<Muscle>, modifier: Modifier = Modifier) {
    val c = R.colors
    val desc = "Muscles worked: " + (primary.map { it.label } + secondary.map { "${it.label} (secondary)" }).joinToString()
    Row(modifier.fillMaxWidth().semantics { contentDescription = desc }, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        listOf(true, false).forEach { front ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().aspectRatio(0.55f)) {
                    drawBody(front, primary.toSet(), secondary.toSet(), c.surfaceAlt, c.accent, c.accent.copy(alpha = 0.35f), c.line)
                }
                Text(if (front) "Front" else "Back", style = R.type.caption, color = c.textTertiary)
            }
        }
    }
}

private fun DrawScope.drawBody(front: Boolean, primary: Set<Muscle>, secondary: Set<Muscle>, base: Color, hi: Color, lo: Color, line: Color) {
    val w = size.width; val h = size.height
    fun col(vararg m: Muscle) = when { m.any { it in primary } -> hi; m.any { it in secondary } -> lo; else -> base }
    fun rr(x: Float, y: Float, ww: Float, hh: Float, color: Color, r: Float = 0.04f) =
        drawRoundRect(color, Offset(x * w, y * h), Size(ww * w, hh * h), CornerRadius(r * w, r * w))
    fun mirror(x: Float, y: Float, ww: Float, hh: Float, color: Color, r: Float = 0.04f) {
        rr(x, y, ww, hh, color, r); rr(1f - x - ww, y, ww, hh, color, r)
    }
    // Head & neck
    drawCircle(base, 0.09f * w, Offset(0.5f * w, 0.065f * h))
    rr(0.45f, 0.11f, 0.10f, 0.04f, if (!front) col(Muscle.TRAPS) else base)
    if (front) {
        mirror(0.22f, 0.15f, 0.14f, 0.06f, col(Muscle.FRONT_DELTS, Muscle.SIDE_DELTS), 0.06f)   // delts
        mirror(0.33f, 0.155f, 0.165f, 0.10f, col(Muscle.CHEST))                                 // pecs
        rr(0.38f, 0.265f, 0.24f, 0.17f, col(Muscle.ABS))                                        // abs
        mirror(0.31f, 0.27f, 0.065f, 0.15f, col(Muscle.OBLIQUES))                               // obliques
        mirror(0.17f, 0.215f, 0.09f, 0.12f, col(Muscle.BICEPS), 0.045f)                         // biceps
        mirror(0.13f, 0.345f, 0.08f, 0.14f, col(Muscle.FOREARMS), 0.04f)                        // forearms
        mirror(0.31f, 0.46f, 0.17f, 0.22f, col(Muscle.QUADS), 0.06f)                            // quads
        mirror(0.455f, 0.47f, 0.045f, 0.13f, col(Muscle.ADDUCTORS), 0.02f)                      // adductors
        mirror(0.32f, 0.72f, 0.12f, 0.20f, base, 0.05f)                                         // shins
    } else {
        mirror(0.22f, 0.15f, 0.14f, 0.06f, col(Muscle.REAR_DELTS, Muscle.SIDE_DELTS), 0.06f)
        rr(0.36f, 0.15f, 0.28f, 0.09f, col(Muscle.UPPER_BACK, Muscle.TRAPS))                    // upper back
        mirror(0.31f, 0.24f, 0.13f, 0.13f, col(Muscle.LATS))                                    // lats
        rr(0.42f, 0.30f, 0.16f, 0.12f, col(Muscle.LOWER_BACK))                                  // lower back
        mirror(0.17f, 0.215f, 0.09f, 0.12f, col(Muscle.TRICEPS), 0.045f)                        // triceps
        mirror(0.13f, 0.345f, 0.08f, 0.14f, col(Muscle.FOREARMS), 0.04f)
        mirror(0.31f, 0.42f, 0.185f, 0.09f, col(Muscle.GLUTES), 0.07f)                          // glutes
        mirror(0.31f, 0.52f, 0.17f, 0.18f, col(Muscle.HAMSTRINGS), 0.06f)                       // hamstrings
        mirror(0.32f, 0.72f, 0.12f, 0.17f, col(Muscle.CALVES), 0.05f)                           // calves
    }
    // Feet
    mirror(0.32f, 0.93f, 0.12f, 0.04f, base, 0.02f)
    drawLine(line, Offset(0.5f * w, 0.15f * h), Offset(0.5f * w, 0.44f * h), strokeWidth = 1f)
}
