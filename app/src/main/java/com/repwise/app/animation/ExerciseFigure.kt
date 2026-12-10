package com.repwise.app.animation

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.repwise.app.animation.model.Body
import com.repwise.app.animation.model.FigureView
import com.repwise.app.animation.model.Joint
import com.repwise.app.animation.model.Kinematics
import com.repwise.app.animation.model.Motion
import com.repwise.app.animation.model.Pose
import com.repwise.app.animation.model.Prop
import com.repwise.app.animation.model.Vec2
import com.repwise.app.animation.model.limbDir
import com.repwise.app.animation.model.torsoDir
import com.repwise.app.content.exercise.Exercise
import com.repwise.app.core.designsystem.R
import com.repwise.app.core.designsystem.Spacing
import com.repwise.app.domain.model.Muscle
import kotlin.math.max
import kotlin.math.min

/** Colours the renderer needs; taken from the theme so demos follow light/dark mode. */
data class FigurePalette(val figure: Color, val far: Color, val accent: Color, val equipment: Color, val floor: Color, val trace: Color)

@Composable
fun rememberPalette(): FigurePalette {
    val c = R.colors
    return FigurePalette(c.figure, c.figureFar, c.accent, c.equipment, c.line, c.accent.copy(alpha = 0.45f))
}

private fun systemAnimationsOff(context: android.content.Context): Boolean =
    runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)

/**
 * Full interactive demo: animated figure with play/pause, scrubber, speed toggle and phase label.
 * With system animations disabled it shows the start and end positions side by side instead.
 */
@Composable
fun ExerciseDemo(exercise: Exercise, modifier: Modifier = Modifier, compact: Boolean = false) {
    val context = LocalContext.current
    val reduced = remember { systemAnimationsOff(context) }
    val motion = exercise.motion
    val palette = rememberPalette()
    val highlight = remember(exercise.id) { exercise.primary.toSet() }
    val description = "Animated demonstration of ${exercise.name}"

    if (reduced) {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            listOf("Start" to 0f, "End" to 1f).forEach { (label, t) ->
                Column(Modifier.weight(1f)) {
                    FigureCanvas(motion, motion.poseAt(t), highlight, palette, Modifier.fillMaxWidth().aspectRatio(0.9f).semantics { contentDescription = "$label position of ${exercise.name}" }, showTrace = true, phaseForward = true)
                    Text(label, style = R.type.caption, color = R.colors.textSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
        return
    }

    var playing by remember { mutableStateOf(true) }
    var cycle by remember(exercise.id) { mutableFloatStateOf(0f) } // 0..1 over a full out-and-back (or loop)
    var speed by remember { mutableFloatStateOf(1f) }
    val pauseSec = if (motion.cyclic) 0f else 0.35f
    val total = motion.outSec + motion.backSec + 2 * pauseSec

    LaunchedEffect(playing, speed, exercise.id) {
        if (!playing) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = (now - last) / 1_000_000_000f
                    cycle = (cycle + dt * speed / total) % 1f
                }
                last = now
            }
        }
    }

    // Map the cycle to motion progress: pause at start, out, pause at end, back.
    val tSec = cycle * total
    val (progress, forward) = when {
        motion.cyclic -> cycle to true
        tSec < pauseSec -> 0f to true
        tSec < pauseSec + motion.outSec -> ((tSec - pauseSec) / motion.outSec) to true
        tSec < 2 * pauseSec + motion.outSec -> 1f to false
        else -> (1f - (tSec - 2 * pauseSec - motion.outSec) / motion.backSec).coerceIn(0f, 1f) to false
    }
    val pose = motion.poseAt(progress)
    val phase = when {
        motion.isometric -> "Hold"
        motion.cyclic -> motion.phaseOut
        forward -> motion.phaseOut
        else -> motion.phaseBack
    }

    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(if (compact) 1.5f else 1.15f)
                .clip(RoundedCornerShape(Spacing.cardRadius)).background(R.colors.surfaceAlt.copy(alpha = 0.5f)),
        ) {
            FigureCanvas(motion, pose, highlight, palette, Modifier.fillMaxSize().semantics { contentDescription = description }, showTrace = true, phaseForward = forward)
            Text(
                phase, style = R.type.label, color = R.colors.accent,
                modifier = Modifier.align(Alignment.TopStart).padding(Spacing.m),
            )
            if (!motion.isometric && !motion.cyclic) {
                Text(
                    if (forward) "${fmtSec(motion.outSec / speed)}" else "${fmtSec(motion.backSec / speed)}",
                    style = R.type.caption, color = R.colors.textTertiary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.m),
                )
            }
        }
        if (!compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { playing = !playing }) {
                    Icon(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, if (playing) "Pause demo" else "Play demo", tint = R.colors.textPrimary)
                }
                Slider(
                    value = cycle, onValueChange = { playing = false; cycle = it }, modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = R.colors.accent, activeTrackColor = R.colors.accent, inactiveTrackColor = R.colors.surfaceAlt),
                )
                Box(
                    Modifier.padding(start = Spacing.s).clip(RoundedCornerShape(8.dp)).background(R.colors.surfaceAlt)
                        .clickable { speed = if (speed == 1f) 0.5f else 1f }
                        .semantics { contentDescription = "Playback speed, tap to change" }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(if (speed == 1f) "1×" else "0.5×", style = R.type.label, color = R.colors.textPrimary)
                }
            }
        }
    }
}

private fun fmtSec(s: Float) = if (s >= 10) "${s.toInt()} s" else "%.1f s".format(s)

/** Static or externally driven figure. Used for thumbnails and the reduced-motion layout. */
@Composable
fun FigureCanvas(
    motion: Motion,
    pose: Pose,
    highlight: Set<Muscle>,
    palette: FigurePalette,
    modifier: Modifier = Modifier,
    showTrace: Boolean = false,
    phaseForward: Boolean = true,
) {
    val bounds = remember(motion) { bounds(motion) }
    val tracePath = remember(motion) { if (showTrace && !motion.isometric) (0..24).map { jointAt(motion, motion.poseAt(it / 24f), motion.trace) } else emptyList() }
    Canvas(modifier) {
        val pad = 0.08f
        val bw = bounds.second.x - bounds.first.x
        val bh = bounds.second.y - bounds.first.y
        val s = min(size.width / (bw * (1 + 2 * pad)), size.height / (bh * (1 + 2 * pad)))
        val cx = (bounds.first.x + bounds.second.x) / 2
        val cy = (bounds.first.y + bounds.second.y) / 2
        val m = Mapper(s, size.width / 2 - cx * s, size.height / 2 + cy * s)
        drawFigure(motion, pose, highlight, palette, m, tracePath, phaseForward)
    }
}

/** World (y up) → canvas (y down). */
private class Mapper(val s: Float, val ox: Float, val oy: Float) {
    fun p(v: Vec2) = Offset(ox + v.x * s, oy - v.y * s)
    fun len(world: Float) = world * s
}

private fun jointAt(m: Motion, p: Pose, j: Joint): Vec2 = Kinematics.solve(p, m.anchorFor(), m.view).getValue(j)

/** Bounding box of the figure and props over the whole motion, so every demo is auto-fitted. */
private fun bounds(m: Motion): Pair<Vec2, Vec2> {
    var minX = Float.MAX_VALUE; var minY = 0f; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
    fun add(v: Vec2, r: Float = 0f) { minX = min(minX, v.x - r); maxX = max(maxX, v.x + r); minY = min(minY, v.y - r); maxY = max(maxY, v.y + r) }
    for (i in 0..12) {
        val j = Kinematics.solve(m.poseAt(i / 12f), m.anchorFor(), m.view)
        j.forEach { (joint, v) -> add(v, if (joint == Joint.HEAD) Body.HEAD_R + 0.01f else 0.04f) }
    }
    m.props.forEach { p ->
        when (p) {
            is Prop.Bench -> { add(Vec2(p.x1, p.height)); add(Vec2(p.x2, p.height)); p.backrestDeg?.let { add(Vec2(p.backX, p.height) + torsoDir(-it) * p.backLength) } }
            is Prop.Box -> { add(Vec2(p.x1, p.height)); add(Vec2(p.x2, 0f)) }
            is Prop.Rail -> { add(Vec2(p.x1, p.y1)); add(Vec2(p.x2, p.y2)) }
            is Prop.Cable -> add(Vec2(p.pulleyX, p.pulleyY), 0.03f)
            is Prop.Band -> add(Vec2(p.fromX, p.fromY), 0.02f)
            is Prop.FixedBar -> add(Vec2(p.x, p.y), 0.03f)
            is Prop.Crank -> add(Vec2(p.cx, p.cy), p.r + 0.02f)
            else -> {}
        }
    }
    // Keep a little floor visible on both sides.
    minX -= 0.08f; maxX += 0.08f
    return Vec2(minX, minY - 0.02f) to Vec2(maxX, maxY + 0.02f)
}

private enum class Seg { TORSO, UPPER_ARM, FOREARM, THIGH, SHIN }

private fun highlightFor(seg: Seg, muscles: Set<Muscle>): Pair<Boolean, Boolean> {
    // Returns (front highlighted, back highlighted) relative to the segment's anterior side.
    fun any(vararg m: Muscle) = m.any { it in muscles }
    return when (seg) {
        Seg.TORSO -> any(Muscle.CHEST, Muscle.ABS, Muscle.OBLIQUES) to any(Muscle.LATS, Muscle.UPPER_BACK, Muscle.TRAPS, Muscle.LOWER_BACK)
        Seg.UPPER_ARM -> any(Muscle.BICEPS, Muscle.FRONT_DELTS) to any(Muscle.TRICEPS, Muscle.REAR_DELTS)
        Seg.FOREARM -> any(Muscle.FOREARMS) to false
        Seg.THIGH -> any(Muscle.QUADS, Muscle.ADDUCTORS) to any(Muscle.HAMSTRINGS, Muscle.GLUTES)
        Seg.SHIN -> false to any(Muscle.CALVES)
    }
}

private fun DrawScope.drawFigure(
    motion: Motion, pose: Pose, muscles: Set<Muscle>, pal: FigurePalette, m: Mapper, trace: List<Vec2>, forward: Boolean,
) {
    val j = Kinematics.solve(pose, motion.anchorFor(), motion.view)
    fun J(x: Joint) = j.getValue(x)

    // Floor
    drawLine(pal.floor, Offset(0f, m.oy), Offset(size.width, m.oy), strokeWidth = 2f)

    // Props behind the figure
    motion.props.forEach { p ->
        when (p) {
            is Prop.Bench -> {
                drawLine(pal.equipment, m.p(Vec2(p.x1, p.height)), m.p(Vec2(p.x2, p.height)), m.len(0.03f), StrokeCap.Round)
                drawLine(pal.equipment, m.p(Vec2((p.x1 + p.x2) / 2, 0f)), m.p(Vec2((p.x1 + p.x2) / 2, p.height)), m.len(0.014f))
                p.backrestDeg?.let { d ->
                    drawLine(pal.equipment, m.p(Vec2(p.backX, p.height)), m.p(Vec2(p.backX, p.height) + torsoDir(-d) * p.backLength), m.len(0.03f), StrokeCap.Round)
                }
            }
            is Prop.Box -> {
                drawRect(pal.equipment.copy(alpha = 0.18f), topLeft = m.p(Vec2(p.x1, p.height)), size = Size(m.len(p.x2 - p.x1), m.len(p.height)))
                drawLine(pal.equipment, m.p(Vec2(p.x1, p.height)), m.p(Vec2(p.x2, p.height)), m.len(0.018f), StrokeCap.Round)
            }
            is Prop.Rail -> drawLine(pal.equipment.copy(alpha = 0.5f), m.p(Vec2(p.x1, p.y1)), m.p(Vec2(p.x2, p.y2)), m.len(0.008f))
            is Prop.FixedBar -> drawCircle(pal.equipment, m.len(0.014f), m.p(Vec2(p.x, p.y)))
            is Prop.Cable -> {
                drawLine(pal.equipment, m.p(Vec2(p.pulleyX, p.pulleyY)), m.p(J(p.at)), m.len(0.006f))
                drawCircle(pal.equipment, m.len(0.02f), m.p(Vec2(p.pulleyX, p.pulleyY)))
            }
            is Prop.Band -> drawLine(pal.accent.copy(alpha = 0.7f), m.p(Vec2(p.fromX, p.fromY)), m.p(J(p.at)), m.len(0.009f), StrokeCap.Round)
            is Prop.Link -> drawLine(pal.accent.copy(alpha = 0.7f), m.p(J(p.a)), m.p(J(p.b)), m.len(0.009f), StrokeCap.Round)
            is Prop.Crank -> drawCircle(pal.equipment, m.len(p.r), m.p(Vec2(p.cx, p.cy)), style = Stroke(m.len(0.008f)))
            else -> {}
        }
    }

    // Movement path
    if (trace.size > 1) {
        val path = Path().apply {
            moveTo(m.p(trace.first()).x, m.p(trace.first()).y)
            trace.drop(1).forEach { lineTo(m.p(it).x, m.p(it).y) }
        }
        drawPath(path, pal.trace, style = Stroke(m.len(0.006f), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))
        val tip = if (forward) trace.last() else trace.first()
        val prev = if (forward) trace[trace.size - 2] else trace[1]
        drawArrowHead(m.p(prev), m.p(tip), pal.trace, m.len(0.03f))
    }

    val wTorso = 0.072f; val wThigh = 0.052f; val wShin = 0.042f; val wUpper = 0.040f; val wFore = 0.034f

    fun limb(a: Joint, b: Joint, w: Float, color: Color, seg: Seg?, anteriorCcw: Boolean, isNear: Boolean) {
        drawLine(color, m.p(J(a)), m.p(J(b)), m.len(w), StrokeCap.Round)
        if (seg == null || !isNear) return
        val (front, back) = highlightFor(seg, muscles)
        if (!front && !back) return
        val d = J(b) - J(a)
        val len = d.length().coerceAtLeast(1e-4f)
        val u = d * (1f / len)
        val ccw = Vec2(-u.y, u.x)
        val anterior = if (anteriorCcw) ccw else ccw * -1f
        val inset = 0.18f
        fun stripe(side: Vec2) {
            val o = side * (w * 0.22f)
            drawLine(pal.accent, m.p(J(a) + d * inset + o), m.p(J(a) + d * (1 - inset) + o), m.len(w * 0.48f), StrokeCap.Round)
        }
        if (front) stripe(anterior)
        if (back) stripe(anterior * -1f)
    }

    if (motion.view == FigureView.SIDE) {
        // Far side (dimmed, no highlight)
        limb(Joint.HIP, Joint.KNEE_FAR, wThigh, pal.far, null, true, false)
        limb(Joint.KNEE_FAR, Joint.ANKLE_FAR, wShin, pal.far, null, true, false)
        drawLine(pal.far, m.p(J(Joint.ANKLE_FAR)), m.p(J(Joint.TOE_FAR)), m.len(0.026f), StrokeCap.Round)
        limb(Joint.SHOULDER, Joint.ELBOW_FAR, wUpper, pal.far, null, true, false)
        limb(Joint.ELBOW_FAR, Joint.HAND_FAR, wFore, pal.far, null, true, false)

        // Torso: anterior (chest) side is clockwise of hip→neck when facing +x.
        limb(Joint.HIP, Joint.NECK, wTorso, pal.figure, Seg.TORSO, anteriorCcw = false, isNear = true)
        if (Muscle.GLUTES in muscles) {
            val n = J(Joint.NECK) - J(Joint.HIP); val ln = n.length()
            val back = Vec2(-n.y / ln, n.x / ln)
            drawCircle(pal.accent, m.len(0.03f), m.p(J(Joint.HIP) + back * 0.018f))
        }
        if (muscles.any { it == Muscle.SIDE_DELTS || it == Muscle.FRONT_DELTS || it == Muscle.REAR_DELTS }) {
            drawCircle(pal.accent, m.len(0.026f), m.p(J(Joint.SHOULDER)))
        }
        drawCircle(pal.figure, m.len(Body.HEAD_R), m.p(J(Joint.HEAD)))
        limb(Joint.HIP, Joint.KNEE, wThigh, pal.figure, Seg.THIGH, true, true)
        limb(Joint.KNEE, Joint.ANKLE, wShin, pal.figure, Seg.SHIN, true, true)
        drawLine(pal.figure, m.p(J(Joint.ANKLE)), m.p(J(Joint.TOE)), m.len(0.026f), StrokeCap.Round)
        limb(Joint.SHOULDER, Joint.ELBOW, wUpper, pal.figure, Seg.UPPER_ARM, true, true)
        limb(Joint.ELBOW, Joint.HAND, wFore, pal.figure, Seg.FOREARM, true, true)
    } else {
        val hipL = J(Joint.HIP) + Vec2(-0.055f, 0f); val hipR = J(Joint.HIP) + Vec2(0.055f, 0f)
        val shL = J(Joint.NECK) + Vec2(-0.09f, -Body.SHOULDER_DROP)
        val col = { seg: Seg -> if (highlightFor(seg, muscles).let { it.first || it.second }) pal.accent else pal.figure }
        drawLine(pal.figure, m.p(hipL), m.p(J(Joint.KNEE_FAR)), m.len(wThigh), StrokeCap.Round)
        drawLine(pal.figure, m.p(J(Joint.KNEE_FAR)), m.p(J(Joint.ANKLE_FAR)), m.len(wShin), StrokeCap.Round)
        drawLine(pal.figure, m.p(hipR), m.p(J(Joint.KNEE)), m.len(wThigh), StrokeCap.Round)
        drawLine(pal.figure, m.p(J(Joint.KNEE)), m.p(J(Joint.ANKLE)), m.len(wShin), StrokeCap.Round)
        drawLine(pal.figure, m.p(hipL), m.p(hipR), m.len(wThigh), StrokeCap.Round)
        drawLine(pal.figure, m.p(J(Joint.HIP)), m.p(J(Joint.NECK)), m.len(wTorso), StrokeCap.Round)
        drawLine(pal.figure, m.p(shL), m.p(J(Joint.SHOULDER)), m.len(0.05f), StrokeCap.Round)
        val delt = muscles.any { it == Muscle.SIDE_DELTS || it == Muscle.REAR_DELTS || it == Muscle.FRONT_DELTS }
        val armColor = if (delt) pal.accent else col(Seg.UPPER_ARM)
        drawLine(armColor, m.p(shL), m.p(J(Joint.ELBOW_FAR)), m.len(wUpper), StrokeCap.Round)
        drawLine(pal.figure, m.p(J(Joint.ELBOW_FAR)), m.p(J(Joint.HAND_FAR)), m.len(wFore), StrokeCap.Round)
        drawLine(armColor, m.p(J(Joint.SHOULDER)), m.p(J(Joint.ELBOW)), m.len(wUpper), StrokeCap.Round)
        drawLine(pal.figure, m.p(J(Joint.ELBOW)), m.p(J(Joint.HAND)), m.len(wFore), StrokeCap.Round)
        if (Muscle.CHEST in muscles || Muscle.UPPER_BACK in muscles || Muscle.REAR_DELTS in muscles) {
            drawLine(pal.accent, m.p(J(Joint.NECK) + Vec2(-0.05f, -0.07f)), m.p(J(Joint.NECK) + Vec2(0.05f, -0.07f)), m.len(0.04f), StrokeCap.Round)
        }
        drawCircle(pal.figure, m.len(Body.HEAD_R), m.p(J(Joint.HEAD)))
    }

    // Props in front of the figure (held weights, pads, platforms)
    motion.props.forEach { p ->
        when (p) {
            is Prop.Barbell -> {
                val c = m.p(J(p.at) + Vec2(p.dx, p.dy))
                drawCircle(pal.equipment.copy(alpha = 0.25f), m.len(p.plateRadius), c)
                drawCircle(pal.equipment, m.len(p.plateRadius), c, style = Stroke(m.len(0.016f)))
                drawCircle(pal.equipment, m.len(0.014f), c)
            }
            is Prop.Dumbbell -> {
                if (motion.view == FigureView.SIDE && p.alsoFar && p.at == Joint.HAND) drawDumbbell(m.p(J(Joint.HAND_FAR)), m.len(0.03f), pal.far)
                drawDumbbell(m.p(J(p.at)), m.len(0.03f), pal.equipment)
                if (motion.view == FigureView.FRONT && p.alsoFar) drawDumbbell(m.p(J(Joint.HAND_FAR)), m.len(0.03f), pal.equipment)
            }
            is Prop.Kettlebell -> drawCircle(pal.equipment, m.len(0.04f), m.p(J(p.at) + Vec2(0f, -0.045f)))
            is Prop.Pad -> drawCircle(pal.equipment, m.len(p.radius), m.p(J(p.at) + Vec2(p.dx, p.dy)))
            is Prop.Platform -> {
                val c = J(p.at); val d = limbDir(p.angleDeg) * (p.length / 2)
                drawLine(pal.equipment, m.p(c - d), m.p(c + d), m.len(0.022f), StrokeCap.Round)
            }
            else -> {}
        }
    }
}

private fun DrawScope.drawDumbbell(c: Offset, r: Float, color: Color) {
    drawCircle(color, r, c)
    drawCircle(Color.White.copy(alpha = 0.25f), r * 0.45f, c)
}

private fun DrawScope.drawArrowHead(from: Offset, to: Offset, color: Color, size: Float) {
    val dx = to.x - from.x; val dy = to.y - from.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1e-3f)
    val ux = dx / len; val uy = dy / len
    val left = Offset(to.x - ux * size - uy * size * 0.6f, to.y - uy * size + ux * size * 0.6f)
    val right = Offset(to.x - ux * size + uy * size * 0.6f, to.y - uy * size - ux * size * 0.6f)
    val path = Path().apply { moveTo(to.x, to.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close() }
    drawPath(path, color)
}
