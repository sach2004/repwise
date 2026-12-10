package com.repwise.app.animation

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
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
import com.repwise.app.core.designsystem.pressable
import com.repwise.app.core.designsystem.rememberHaptics
import com.repwise.app.domain.model.Muscle
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Colours the renderer needs; taken from the theme so demos follow light/dark mode. */
data class FigurePalette(
    val figure: Color,
    val shade: Color,
    val far: Color,
    val accent: Color,
    val equipment: Color,
    val floor: Color,
    val stage: Color,
    val isDark: Boolean,
)

@Composable
fun rememberPalette(): FigurePalette {
    val c = R.colors
    return remember(c) { FigurePalette(c.figure, c.figureShade, c.figureFar, c.accent, c.equipment, c.line, c.stage, c.isDark) }
}

private fun systemAnimationsOff(context: android.content.Context): Boolean =
    runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)

/** Where the demo is in its loop: pose progress along the keyframes, direction, and the phase label. */
private data class Playhead(val progress: Float, val forward: Boolean, val phase: String)

private fun playhead(motion: Motion, cycle: Float, pauseSec: Float): Playhead {
    val total = motion.outSec + motion.backSec + 2 * pauseSec
    val tSec = cycle * total
    val (progress, forward) = when {
        motion.cyclic -> cycle to true
        tSec < pauseSec -> 0f to true
        tSec < pauseSec + motion.outSec -> ((tSec - pauseSec) / motion.outSec) to true
        tSec < 2 * pauseSec + motion.outSec -> 1f to false
        else -> (1f - (tSec - 2 * pauseSec - motion.outSec) / motion.backSec).coerceIn(0f, 1f) to false
    }
    val phase = when {
        motion.isometric -> "Hold"
        motion.cyclic || forward -> motion.phaseOut
        else -> motion.phaseBack
    }
    return Playhead(progress, forward, phase)
}

/**
 * Animated exercise demonstration.
 *
 * [compact] = inline hero (tap to pause, phase chip only). Full mode adds a scrubber and a speed toggle.
 * With system animations disabled it shows the start and end positions side by side instead.
 */
@Composable
fun ExerciseDemo(exercise: Exercise, modifier: Modifier = Modifier, compact: Boolean = false, aspect: Float = if (compact) 1.45f else 1.1f) {
    val context = LocalContext.current
    val reduced = remember { systemAnimationsOff(context) }
    val motion = exercise.motion
    val palette = rememberPalette()
    val highlight = remember(exercise.id) { exercise.primary.toSet() }
    val description = "Animated demonstration of ${exercise.name}"
    val c = R.colors

    if (reduced) {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            listOf("Start" to 0f, "End" to 1f).forEach { (label, t) ->
                Column(Modifier.weight(1f)) {
                    FigureCanvas(
                        motion, motion.poseAt(t), highlight, palette,
                        Modifier.fillMaxWidth().aspectRatio(0.9f).clip(RoundedCornerShape(Spacing.cardRadius)).background(c.stage)
                            .semantics { contentDescription = "$label position of ${exercise.name}" },
                        effort = t, stage = true,
                    )
                    Text(label, style = R.type.caption, color = c.textSecondary, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp))
                }
            }
        }
        return
    }

    var playing by remember { mutableStateOf(true) }
    var cycle by remember(exercise.id) { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(1f) }
    val pauseSec = if (motion.cyclic) 0f else 0.28f
    val total = motion.outSec + motion.backSec + 2 * pauseSec
    val haptics = rememberHaptics()

    LaunchedEffect(playing, speed, exercise.id) {
        if (!playing) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) cycle = (cycle + (now - last) / 1_000_000_000f * speed / total) % 1f
                last = now
            }
        }
    }

    val head = playhead(motion, cycle, pauseSec)
    val pose = motion.poseAt(head.progress)
    val pausedIcon by animateFloatAsState(if (playing) 0f else 1f, label = "pausedIcon")

    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(aspect).clip(RoundedCornerShape(Spacing.cardRadius)).background(c.stage)
                .pointerInput(exercise.id) { detectTapGestures { haptics.tick(); playing = !playing } },
        ) {
            FigureCanvas(
                motion, pose, highlight, palette, Modifier.fillMaxSize().semantics { contentDescription = description },
                trailFrom = head.progress, forward = head.forward, effort = head.progress, stage = true, glow = true,
            )
            AnimatedContent(
                targetState = head.phase,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.align(Alignment.TopStart).padding(Spacing.m),
                label = "phase",
            ) { phase ->
                Row(
                    Modifier.clip(CircleShape).background(c.surface.copy(alpha = if (c.isDark) 0.7f else 0.9f)).padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(c.accent))
                    Spacer(Modifier.width(6.dp))
                    Text(phase, style = R.type.label, color = c.textPrimary)
                }
            }
            if (pausedIcon > 0.01f) {
                Box(
                    Modifier.align(Alignment.Center).size(56.dp).clip(CircleShape)
                        .background(c.surface.copy(alpha = 0.85f * pausedIcon)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.PlayArrow, "Play demonstration", tint = c.textPrimary.copy(alpha = pausedIcon), modifier = Modifier.size(30.dp)) }
            }
        }
        if (!compact) {
            Row(Modifier.fillMaxWidth().padding(top = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).pressable(scale = 0.9f, haptic = true) { playing = !playing }.clip(CircleShape).background(c.surfaceAlt),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(playing, transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "pp") { p ->
                        Icon(if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (p) "Pause demo" else "Play demo", tint = c.textPrimary, modifier = Modifier.size(22.dp))
                    }
                }
                Scrubber(cycle, { playing = false; cycle = it }, Modifier.weight(1f).padding(horizontal = Spacing.m))
                Box(
                    Modifier.pressable(haptic = true) { speed = if (speed == 1f) 0.5f else 1f }.clip(CircleShape).background(c.surfaceAlt)
                        .semantics { contentDescription = "Playback speed, tap to change" }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) { Text(if (speed == 1f) "1×" else "½×", style = R.type.label, color = c.textPrimary) }
            }
        }
    }
}

/** Thin scrubber: drag or tap anywhere on the track. */
@Composable
private fun Scrubber(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val c = R.colors
    Canvas(
        modifier.height(32.dp)
            .pointerInput(Unit) { detectTapGestures { onChange((it.x / size.width).coerceIn(0f, 0.999f)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> onChange((change.position.x / size.width).coerceIn(0f, 0.999f)) } }
            .semantics { contentDescription = "Demonstration position" },
    ) {
        val y = size.height / 2
        val h = 4.dp.toPx()
        drawLine(c.surfaceHigh, Offset(0f, y), Offset(size.width, y), h, StrokeCap.Round)
        drawLine(c.textPrimary, Offset(0f, y), Offset(size.width * value, y), h, StrokeCap.Round)
        drawCircle(c.textPrimary, 7.dp.toPx(), Offset(size.width * value, y))
    }
}

/**
 * Figure renderer. Static when driven by a fixed pose (thumbnails), or animated by [ExerciseDemo].
 *
 * @param trailFrom pose progress of the current frame; when set, a fading comet trail is drawn behind
 *   the traced joint in the direction of travel.
 * @param effort 0..1, how contracted the working muscles are; drives the ember glow.
 */
@Composable
fun FigureCanvas(
    motion: Motion,
    pose: Pose,
    highlight: Set<Muscle>,
    palette: FigurePalette,
    modifier: Modifier = Modifier,
    trailFrom: Float? = null,
    forward: Boolean = true,
    effort: Float = 0.8f,
    stage: Boolean = false,
    glow: Boolean = false,
) {
    val bounds = remember(motion) { bounds(motion) }
    val guide = remember(motion) { if (!motion.isometric) (0..32).map { jointAt(motion, motion.poseAt(it / 32f), motion.trace) } else emptyList() }
    Canvas(modifier) {
        val pad = if (stage) 0.1f else 0.06f
        val bw = bounds.second.x - bounds.first.x
        val bh = bounds.second.y - bounds.first.y
        val s = min(size.width / (bw * (1 + 2 * pad)), size.height / (bh * (1 + 2 * pad)))
        val cx = (bounds.first.x + bounds.second.x) / 2
        val cy = (bounds.first.y + bounds.second.y) / 2
        val m = Mapper(s, size.width / 2 - cx * s, size.height / 2 + cy * s)
        if (stage) drawStage(palette, m)
        val trail = trailFrom?.takeIf { !motion.isometric }?.let { p ->
            val dir = if (motion.cyclic || forward) -1f else 1f
            (0..14).mapNotNull { k ->
                val q = p + dir * k * 0.022f
                val qq = if (motion.cyclic) ((q % 1f) + 1f) % 1f else q
                if (!motion.cyclic && (qq < 0f || qq > 1f)) null else jointAt(motion, motion.poseAt(qq), motion.trace)
            }
        } ?: emptyList()
        drawFigure(motion, pose, highlight, palette, m, guide, trail, effort.coerceIn(0f, 1f), glow)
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
    for (i in 0..16) {
        val j = Kinematics.solve(m.poseAt(i / 16f), m.anchorFor(), m.view)
        j.forEach { (joint, v) -> add(v, if (joint == Joint.HEAD) Body.HEAD_R + 0.012f else 0.045f) }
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
    minX -= 0.1f; maxX += 0.1f
    return Vec2(minX, minY - 0.03f) to Vec2(maxX, maxY + 0.02f)
}

private enum class Seg { TORSO, UPPER_ARM, FOREARM, THIGH, SHIN }

/** (front highlighted, back highlighted) relative to the segment's anterior side. */
private fun highlightFor(seg: Seg, muscles: Set<Muscle>): Pair<Boolean, Boolean> {
    fun any(vararg m: Muscle) = m.any { it in muscles }
    return when (seg) {
        Seg.TORSO -> any(Muscle.CHEST, Muscle.ABS, Muscle.OBLIQUES) to any(Muscle.LATS, Muscle.UPPER_BACK, Muscle.TRAPS, Muscle.LOWER_BACK)
        Seg.UPPER_ARM -> any(Muscle.BICEPS, Muscle.FRONT_DELTS) to any(Muscle.TRICEPS, Muscle.REAR_DELTS)
        Seg.FOREARM -> any(Muscle.FOREARMS) to false
        Seg.THIGH -> any(Muscle.QUADS, Muscle.ADDUCTORS) to any(Muscle.HAMSTRINGS, Muscle.GLUTES)
        Seg.SHIN -> false to any(Muscle.CALVES)
    }
}

// -------------------------------------------------------------------------------------------------
// Drawing primitives
// -------------------------------------------------------------------------------------------------

/** Spotlight behind the figure and a floor that fades out toward the edges. */
private fun DrawScope.drawStage(pal: FigurePalette, m: Mapper) {
    val center = Offset(size.width / 2, size.height * 0.42f)
    val lift = if (pal.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.9f)
    drawRect(Brush.radialGradient(listOf(lift, Color.Transparent), center, size.maxDimension * 0.6f))
    val floorY = m.oy
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, pal.floor, pal.floor, Color.Transparent)),
        Offset(0f, floorY), Offset(size.width, floorY), strokeWidth = 1.5.dp.toPx(),
    )
}

/** A limb drawn as a tapered capsule from [a] (radius [ra]) to [b] (radius [rb]). */
private fun DrawScope.capsule(a: Offset, b: Offset, ra: Float, rb: Float, brush: Brush) {
    val dx = b.x - a.x; val dy = b.y - a.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
    val nx = -dy / len; val ny = dx / len
    val path = Path().apply {
        moveTo(a.x + nx * ra, a.y + ny * ra)
        lineTo(b.x + nx * rb, b.y + ny * rb)
        lineTo(b.x - nx * rb, b.y - ny * rb)
        lineTo(a.x - nx * ra, a.y - ny * ra)
        close()
    }
    drawPath(path, brush)
    drawCircle(brush, ra, a)
    drawCircle(brush, rb, b)
}

/** Cylinder shading: lit edge → shaded edge across the limb. */
private fun shading(a: Offset, b: Offset, r: Float, lit: Color, shade: Color): Brush {
    val dx = b.x - a.x; val dy = b.y - a.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
    val nx = -dy / len; val ny = dx / len
    val mid = Offset((a.x + b.x) / 2, (a.y + b.y) / 2)
    return Brush.linearGradient(listOf(lit, lit, shade), start = Offset(mid.x - nx * r, mid.y - ny * r), end = Offset(mid.x + nx * r, mid.y + ny * r))
}

private fun DrawScope.drawFigure(
    motion: Motion, pose: Pose, muscles: Set<Muscle>, pal: FigurePalette, m: Mapper,
    guide: List<Vec2>, trail: List<Vec2>, effort: Float, glow: Boolean,
) {
    val j = Kinematics.solve(pose, motion.anchorFor(), motion.view)
    fun J(x: Joint) = j.getValue(x)
    fun P(x: Joint) = m.p(J(x))

    // Contact shadow: tighter and darker the closer the body is to the floor.
    val lowest = j.values.minOf { it.y }
    val hipX = J(Joint.HIP).x
    val shadowAlpha = (if (pal.isDark) 0.55f else 0.16f) * (1f - (lowest / 0.5f).coerceIn(0f, 0.8f))
    val shadowCenter = m.p(Vec2(hipX, 0f))
    drawOval(
        Brush.radialGradient(listOf(Color.Black.copy(alpha = shadowAlpha), Color.Transparent), shadowCenter, m.len(0.28f)),
        topLeft = Offset(shadowCenter.x - m.len(0.3f), shadowCenter.y - m.len(0.035f)), size = Size(m.len(0.6f), m.len(0.07f)),
    )

    // Props behind the figure
    val eq = pal.equipment
    val eqSoft = pal.equipment.copy(alpha = 0.35f)
    motion.props.forEach { p ->
        when (p) {
            is Prop.Bench -> {
                val pad = m.len(0.036f)
                drawLine(eq, m.p(Vec2(p.x1, p.height)), m.p(Vec2(p.x2, p.height)), pad, StrokeCap.Round)
                val legX1 = p.x1 + (p.x2 - p.x1) * 0.18f; val legX2 = p.x2 - (p.x2 - p.x1) * 0.18f
                drawLine(eqSoft, m.p(Vec2(legX1, 0f)), m.p(Vec2(legX1, p.height)), m.len(0.014f), StrokeCap.Round)
                drawLine(eqSoft, m.p(Vec2(legX2, 0f)), m.p(Vec2(legX2, p.height)), m.len(0.014f), StrokeCap.Round)
                p.backrestDeg?.let { d ->
                    drawLine(eq, m.p(Vec2(p.backX, p.height)), m.p(Vec2(p.backX, p.height) + torsoDir(-d) * p.backLength), pad, StrokeCap.Round)
                }
            }
            is Prop.Box -> {
                val tl = m.p(Vec2(p.x1, p.height))
                drawRoundRect(eqSoft, topLeft = tl, size = Size(m.len(p.x2 - p.x1), m.len(p.height)), cornerRadius = androidx.compose.ui.geometry.CornerRadius(m.len(0.015f)))
                drawLine(eq, tl, m.p(Vec2(p.x2, p.height)), m.len(0.016f), StrokeCap.Round)
            }
            is Prop.Rail -> drawLine(eq.copy(alpha = 0.45f), m.p(Vec2(p.x1, p.y1)), m.p(Vec2(p.x2, p.y2)), m.len(0.01f), StrokeCap.Round)
            is Prop.FixedBar -> { drawCircle(eq, m.len(0.016f), m.p(Vec2(p.x, p.y))) }
            is Prop.Cable -> {
                drawLine(eq.copy(alpha = 0.7f), m.p(Vec2(p.pulleyX, p.pulleyY)), P(p.at), m.len(0.006f))
                drawCircle(eq, m.len(0.024f), m.p(Vec2(p.pulleyX, p.pulleyY)))
                drawCircle(pal.stage, m.len(0.01f), m.p(Vec2(p.pulleyX, p.pulleyY)))
            }
            is Prop.Band -> drawLine(pal.accent.copy(alpha = 0.6f), m.p(Vec2(p.fromX, p.fromY)), P(p.at), m.len(0.01f), StrokeCap.Round)
            is Prop.Link -> drawLine(pal.accent.copy(alpha = 0.6f), P(p.a), P(p.b), m.len(0.01f), StrokeCap.Round)
            is Prop.Crank -> drawCircle(eq.copy(alpha = 0.6f), m.len(p.r), m.p(Vec2(p.cx, p.cy)), style = Stroke(m.len(0.008f)))
            else -> {}
        }
    }

    // Movement guide: a faint dotted path, plus a comet trail behind the moving joint.
    if (guide.size > 1) {
        val path = Path().apply {
            moveTo(m.p(guide.first()).x, m.p(guide.first()).y)
            guide.drop(1).forEach { lineTo(m.p(it).x, m.p(it).y) }
        }
        drawPath(path, pal.accent.copy(alpha = 0.22f), style = Stroke(m.len(0.005f), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, m.len(0.018f)), 0f)))
    }
    trail.forEachIndexed { k, v ->
        val f = 1f - k / trail.size.toFloat()
        drawCircle(pal.accent.copy(alpha = 0.55f * f * f), m.len(0.004f + 0.011f * f), m.p(v))
    }

    val wTorsoHip = 0.064f; val wTorsoChest = 0.08f
    val wThigh = 0.056f; val wKnee = 0.042f; val wAnkle = 0.03f
    val wShoulder = 0.042f; val wElbow = 0.034f; val wWrist = 0.026f

    // Ember intensity for working muscles. Brightens as the muscle shortens.
    val heat = 0.55f + 0.45f * effort
    val ember = lerp(pal.accent.copy(alpha = 0.75f), pal.accent, heat)

    fun muscleOverlay(a: Joint, b: Joint, ra: Float, rb: Float, seg: Seg, anteriorCcw: Boolean) {
        val (front, back) = highlightFor(seg, muscles)
        if (!front && !back) return
        val A = J(a); val B = J(b)
        val d = B - A
        val len = d.length().coerceAtLeast(1e-4f)
        val u = d * (1f / len)
        val ccw = Vec2(-u.y, u.x)
        val anterior = if (anteriorCcw) ccw else ccw * -1f
        fun belly(side: Vec2) {
            // A muscle belly hugging one side of the limb, fattest at ~40% of its length.
            val o1 = side * (ra * 0.42f); val o2 = side * (rb * 0.42f)
            val s1 = A + d * 0.16f + o1; val mid = A + d * 0.42f + (o1 + o2) * 0.6f; val s2 = A + d * 0.84f + o2
            val r1 = m.len(ra * 0.5f); val rMid = m.len((ra + rb) * 0.36f); val r2 = m.len(rb * 0.36f)
            if (glow) {
                // Two soft layers read as a glow without becoming a blotch.
                val haloA = (if (pal.isDark) 0.10f else 0.07f) + 0.12f * effort
                listOf(1.9f to haloA * 0.45f, 1.4f to haloA).forEach { (k, al) ->
                    val halo = Brush.linearGradient(listOf(pal.accent.copy(alpha = al), pal.accent.copy(alpha = al)))
                    capsule(m.p(s1), m.p(mid), r1 * k, rMid * k, halo)
                    capsule(m.p(mid), m.p(s2), rMid * k, r2 * k, halo)
                }
            }
            val brush = Brush.linearGradient(listOf(ember, lerp(ember, Color.White, if (pal.isDark) 0.22f * effort else 0.12f * effort)), m.p(s1), m.p(s2))
            capsule(m.p(s1), m.p(mid), r1, rMid, brush)
            capsule(m.p(mid), m.p(s2), rMid, r2, brush)
        }
        if (front) belly(anterior)
        if (back) belly(anterior * -1f)
    }

    fun limb(a: Joint, b: Joint, ra: Float, rb: Float, near: Boolean) {
        val pa = P(a); val pb = P(b)
        val brush = if (near) shading(pa, pb, m.len(max(ra, rb)), pal.figure, pal.shade) else Brush.linearGradient(listOf(pal.far, pal.far))
        capsule(pa, pb, m.len(ra), m.len(rb), brush)
    }

    fun foot(ankle: Joint, toe: Joint, near: Boolean) {
        val col = if (near) pal.figure else pal.far
        capsule(P(ankle), P(toe), m.len(0.024f), m.len(0.014f), Brush.linearGradient(listOf(col, col)))
    }

    fun head() {
        val c = P(Joint.HEAD)
        val r = m.len(Body.HEAD_R)
        capsule(P(Joint.NECK), c, m.len(0.024f), m.len(0.022f), Brush.linearGradient(listOf(pal.shade, pal.shade)))
        drawCircle(Brush.radialGradient(listOf(pal.figure, pal.figure, pal.shade), Offset(c.x - r * 0.3f, c.y - r * 0.35f), r * 1.5f), r, c)
    }

    if (motion.view == FigureView.SIDE) {
        // Far side, dimmed.
        limb(Joint.HIP, Joint.KNEE_FAR, wThigh, wKnee, false)
        limb(Joint.KNEE_FAR, Joint.ANKLE_FAR, wKnee, wAnkle, false)
        foot(Joint.ANKLE_FAR, Joint.TOE_FAR, false)
        limb(Joint.SHOULDER, Joint.ELBOW_FAR, wShoulder, wElbow, false)
        limb(Joint.ELBOW_FAR, Joint.HAND_FAR, wElbow, wWrist, false)

        // Torso: chest side is clockwise of hip→neck when facing +x.
        val hip = P(Joint.HIP); val neck = P(Joint.NECK)
        capsule(hip, neck, m.len(wTorsoHip), m.len(wTorsoChest * 0.82f), shading(hip, neck, m.len(wTorsoChest), pal.figure, pal.shade))
        muscleOverlay(Joint.HIP, Joint.NECK, wTorsoHip, wTorsoChest * 0.95f, Seg.TORSO, anteriorCcw = false)
        if (Muscle.GLUTES in muscles) {
            val n = J(Joint.NECK) - J(Joint.HIP); val ln = n.length()
            val back = Vec2(-n.y / ln, n.x / ln)
            val gc = m.p(J(Joint.HIP) + back * 0.022f + n * (0.04f / ln))
            if (glow) { drawCircle(pal.accent.copy(alpha = 0.06f + 0.08f * effort), m.len(0.062f), gc); drawCircle(pal.accent.copy(alpha = 0.1f + 0.12f * effort), m.len(0.046f), gc) }
            drawCircle(ember, m.len(0.032f), gc)
        }
        head()
        limb(Joint.HIP, Joint.KNEE, wThigh, wKnee, true)
        muscleOverlay(Joint.HIP, Joint.KNEE, wThigh, wKnee, Seg.THIGH, true)
        limb(Joint.KNEE, Joint.ANKLE, wKnee, wAnkle, true)
        muscleOverlay(Joint.KNEE, Joint.ANKLE, wKnee, wAnkle, Seg.SHIN, true)
        foot(Joint.ANKLE, Joint.TOE, true)
        limb(Joint.SHOULDER, Joint.ELBOW, wShoulder, wElbow, true)
        muscleOverlay(Joint.SHOULDER, Joint.ELBOW, wShoulder, wElbow, Seg.UPPER_ARM, true)
        if (muscles.any { it == Muscle.SIDE_DELTS || it == Muscle.FRONT_DELTS || it == Muscle.REAR_DELTS }) {
            if (glow) { drawCircle(pal.accent.copy(alpha = 0.06f + 0.08f * effort), m.len(0.058f), P(Joint.SHOULDER)); drawCircle(pal.accent.copy(alpha = 0.1f + 0.12f * effort), m.len(0.043f), P(Joint.SHOULDER)) }
            drawCircle(ember, m.len(0.03f), P(Joint.SHOULDER))
        }
        limb(Joint.ELBOW, Joint.HAND, wElbow, wWrist, true)
        muscleOverlay(Joint.ELBOW, Joint.HAND, wElbow, wWrist, Seg.FOREARM, true)
    } else {
        // Front view: symmetric figure facing the viewer.
        val hipC = J(Joint.HIP)
        val hipL = m.p(hipC + Vec2(-0.055f, 0f)); val hipR = m.p(hipC + Vec2(0.055f, 0f))
        val neck = J(Joint.NECK)
        val shL = m.p(neck + Vec2(-0.09f, -Body.SHOULDER_DROP)); val shR = P(Joint.SHOULDER)
        fun seg(a: Offset, b: Offset, ra: Float, rb: Float) = capsule(a, b, m.len(ra), m.len(rb), shading(a, b, m.len(max(ra, rb)), pal.figure, pal.shade))
        seg(hipL, P(Joint.KNEE_FAR), wThigh, wKnee); seg(P(Joint.KNEE_FAR), P(Joint.ANKLE_FAR), wKnee, wAnkle)
        seg(hipR, P(Joint.KNEE), wThigh, wKnee); seg(P(Joint.KNEE), P(Joint.ANKLE), wKnee, wAnkle)
        // Pelvis + torso as a trapezoid.
        val torso = Path().apply {
            moveTo(hipL.x - m.len(0.03f), hipL.y); lineTo(hipR.x + m.len(0.03f), hipR.y)
            lineTo(shR.x + m.len(0.02f), shR.y); lineTo(shL.x - m.len(0.02f), shL.y); close()
        }
        drawPath(torso, Brush.verticalGradient(listOf(pal.figure, pal.shade), shL.y, hipL.y))
        drawCircle(pal.figure, m.len(0.04f), shL); drawCircle(pal.figure, m.len(0.04f), shR)
        val upperHot = muscles.any { it == Muscle.SIDE_DELTS || it == Muscle.REAR_DELTS || it == Muscle.FRONT_DELTS || it == Muscle.BICEPS || it == Muscle.TRICEPS }
        seg(shL, P(Joint.ELBOW_FAR), wShoulder, wElbow); seg(P(Joint.ELBOW_FAR), P(Joint.HAND_FAR), wElbow, wWrist)
        seg(shR, P(Joint.ELBOW), wShoulder, wElbow); seg(P(Joint.ELBOW), P(Joint.HAND), wElbow, wWrist)
        if (upperHot) {
            listOf(shL, shR).forEach { s ->
                if (glow) { drawCircle(pal.accent.copy(alpha = 0.06f + 0.08f * effort), m.len(0.062f), s); drawCircle(pal.accent.copy(alpha = 0.1f + 0.12f * effort), m.len(0.047f), s) }
                drawCircle(ember, m.len(0.034f), s)
            }
        }
        if (Muscle.CHEST in muscles || Muscle.UPPER_BACK in muscles) {
            val y = neck + Vec2(0f, -0.075f)
            capsule(m.p(y + Vec2(-0.055f, 0f)), m.p(y + Vec2(0.055f, 0f)), m.len(0.026f), m.len(0.026f), Brush.linearGradient(listOf(ember, ember)))
        }
        if (Muscle.QUADS in muscles || Muscle.ADDUCTORS in muscles) {
            listOf(hipL to P(Joint.KNEE_FAR), hipR to P(Joint.KNEE)).forEach { (a, b) ->
                val mid = Offset(a.x + (b.x - a.x) * 0.45f, a.y + (b.y - a.y) * 0.45f)
                capsule(Offset(a.x + (b.x - a.x) * 0.15f, a.y + (b.y - a.y) * 0.15f), mid, m.len(0.024f), m.len(0.03f), Brush.linearGradient(listOf(ember, ember)))
            }
        }
        head()
    }

    // Props in front of the figure (held weights, pads, platforms)
    motion.props.forEach { p ->
        when (p) {
            is Prop.Barbell -> {
                val c = m.p(J(p.at) + Vec2(p.dx, p.dy))
                val r = m.len(p.plateRadius)
                drawCircle(Brush.radialGradient(listOf(eq.copy(alpha = 0.3f), eq.copy(alpha = 0.16f)), c, r), r, c)
                drawCircle(eq, r, c, style = Stroke(m.len(0.012f)))
                drawCircle(eq, r * 0.62f, c, style = Stroke(m.len(0.005f)))
                drawCircle(eq, m.len(0.016f), c)
            }
            is Prop.Dumbbell -> {
                if (motion.view == FigureView.SIDE && p.alsoFar && p.at == Joint.HAND) drawDumbbell(P(Joint.HAND_FAR), m.len(0.032f), pal.far, pal.far)
                drawDumbbell(P(p.at), m.len(0.032f), eq, pal.stage)
                if (motion.view == FigureView.FRONT && p.alsoFar) drawDumbbell(P(Joint.HAND_FAR), m.len(0.032f), eq, pal.stage)
            }
            is Prop.Kettlebell -> {
                val c = m.p(J(p.at) + Vec2(0f, -0.05f))
                drawCircle(eq, m.len(0.042f), c)
                drawCircle(eq, m.len(0.022f), P(p.at), style = Stroke(m.len(0.009f)))
            }
            is Prop.Pad -> drawCircle(eq, m.len(p.radius), m.p(J(p.at) + Vec2(p.dx, p.dy)))
            is Prop.Platform -> {
                val c = J(p.at); val d = limbDir(p.angleDeg) * (p.length / 2)
                drawLine(eq, m.p(c - d), m.p(c + d), m.len(0.024f), StrokeCap.Round)
            }
            else -> {}
        }
    }
}

private fun DrawScope.drawDumbbell(c: Offset, r: Float, color: Color, hole: Color) {
    drawCircle(color, r, c)
    drawCircle(hole.copy(alpha = 0.35f), r * 0.6f, c, style = Stroke(r * 0.18f))
    drawCircle(hole.copy(alpha = 0.5f), r * 0.18f, c)
}
