package com.repwise.app.animation.model

/** Equipment drawn around the figure. Positions are in model space (see [Pose]). */
sealed interface Prop {
    /** Barbell seen end-on (plate) attached to a joint, with an optional offset. */
    data class Barbell(val at: Joint = Joint.HAND, val dx: Float = 0f, val dy: Float = 0f, val plateRadius: Float = 0.11f) : Prop
    data class Dumbbell(val at: Joint = Joint.HAND, val alsoFar: Boolean = true) : Prop
    data class Kettlebell(val at: Joint = Joint.HAND) : Prop
    /** Cable from a fixed pulley to a joint (usually the hand). */
    data class Cable(val pulleyX: Float, val pulleyY: Float, val at: Joint = Joint.HAND) : Prop
    /** Flat pad/seat from x1..x2 at a height, with an optional backrest rising from [backX]. */
    data class Bench(
        val x1: Float, val x2: Float, val height: Float,
        val backrestDeg: Float? = null, val backX: Float = x1, val backLength: Float = 0.42f,
    ) : Prop
    /** Roller pad following a joint (leg extension/curl, hip thrust pad, etc.). */
    data class Pad(val at: Joint, val radius: Float = 0.035f, val dx: Float = 0f, val dy: Float = 0f) : Prop
    /** Fixed horizontal bar seen end-on (pull-up bar, dip handles). */
    data class FixedBar(val x: Float, val y: Float) : Prop
    /** Foot platform following the ankle, perpendicular to [railDeg] (leg press). */
    data class Platform(val at: Joint = Joint.ANKLE, val angleDeg: Float, val length: Float = 0.22f) : Prop
    /** A straight guide rail (Smith machine, hack squat, leg press). */
    data class Rail(val x1: Float, val y1: Float, val x2: Float, val y2: Float) : Prop
    /** A box or step. */
    data class Box(val x1: Float, val x2: Float, val height: Float) : Prop
    /** A resistance band from a fixed point to a joint. */
    data class Band(val fromX: Float, val fromY: Float, val at: Joint = Joint.HAND) : Prop
    /** A band or rope held between two joints (e.g. both hands). */
    data class Link(val a: Joint, val b: Joint) : Prop
    /** Bike crank: a circle the feet follow. */
    data class Crank(val cx: Float, val cy: Float, val r: Float) : Prop
}

/**
 * A complete, renderable movement description.
 * [keyframes] go from the START position to the END of the concentric/working phase; the
 * renderer plays start → end → start in a loop.
 */
data class Motion(
    val view: FigureView = FigureView.SIDE,
    val anchor: Joint,
    val anchorX: Float,
    val anchorY: Float,
    val keyframes: List<Pose>,
    val props: List<Prop> = emptyList(),
    /** Joint whose path is drawn as the "direction of movement" arrow. */
    val trace: Joint = Joint.HAND,
    /** Joints that should remain in contact with the floor (validated by tests). */
    val floorContacts: Set<Joint> = emptySet(),
    /** Seconds for the start → end phase. */
    val outSec: Float = 1.2f,
    /** Seconds for the end → start phase. */
    val backSec: Float = 2.0f,
    /** Label for the start→end phase and the end→start phase. */
    val phaseOut: String = "Lift",
    val phaseBack: String = "Lower",
    /** True when the start keyframe is the top (e.g. RDL starts standing). Only affects labels. */
    val startsAtTop: Boolean = false,
    /** Cyclic motions (walking, cycling) play keyframes in one direction and wrap around. */
    val cyclic: Boolean = false,
    /** Isometric holds render a near-static pose with a hold timer label. */
    val isometric: Boolean = false,
) {
    init {
        require(keyframes.size >= 2) { "A motion needs at least two keyframes" }
    }

    /** Keyframes with angles unwrapped so consecutive frames never differ by more than 180°. */
    val frames: List<Pose> = keyframes.drop(1).fold(listOf(keyframes.first())) { acc, p ->
        acc + Kinematics.unwrapTo(p, acc.last())
    }

    val start: Pose get() = frames.first()
    val end: Pose get() = frames.last()

    fun anchorFor(): Anchor = Anchor(anchor, anchorX, anchorY)

    /**
     * Pose at progress [t] in 0..1 along the keyframe path.
     *
     * The whole phase is eased once (so the movement starts and ends softly) and the keyframes are
     * joined with C1-continuous cubic splines, so the figure never stops at an intermediate keyframe.
     * Non-cyclic motions use monotone (Fritsch–Carlson) tangents, which never overshoot a keyframe and
     * therefore can't push a joint past the range the keyframes were validated for. Cyclic motions use
     * periodic Catmull-Rom tangents so the loop has no visible seam.
     */
    fun poseAt(t: Float): Pose {
        val clamped = t.coerceIn(0f, 1f)
        val u = if (cyclic) clamped else Kinematics.ease(clamped)
        if (frames.size == 2) return Kinematics.interpolate(frames[0], frames[1], u)
        val segs = frames.size - 1
        val pos = u * segs
        val i = pos.toInt().coerceAtMost(segs - 1)
        val local = pos - i
        return Pose(
            torso = channel(i, local) { it.torso },
            upperArm = channel(i, local) { it.upperArm },
            forearm = channel(i, local) { it.forearm },
            thigh = channel(i, local) { it.thigh },
            shin = channel(i, local) { it.shin },
            upperArmFar = if (frames.all { it.upperArmFar == null }) null else channel(i, local) { it.upperArmFar ?: it.upperArm },
            forearmFar = if (frames.all { it.forearmFar == null }) null else channel(i, local) { it.forearmFar ?: it.forearm },
            thighFar = if (frames.all { it.thighFar == null }) null else channel(i, local) { it.thighFar ?: it.thigh },
            shinFar = if (frames.all { it.shinFar == null }) null else channel(i, local) { it.shinFar ?: it.shin },
            foot = channel(i, local) { it.foot },
            footFar = if (frames.all { it.footFar == null }) null else channel(i, local) { it.footFar ?: it.foot },
        )
    }

    /** Cubic Hermite interpolation of one angle channel between knot [i] and [i]+1. */
    private inline fun channel(i: Int, s: Float, get: (Pose) -> Float): Float {
        val y0 = get(frames[i])
        val y1 = get(frames[i + 1])
        val m0 = tangent(i, get)
        val m1 = tangent(i + 1, get)
        val s2 = s * s
        val s3 = s2 * s
        return (2 * s3 - 3 * s2 + 1) * y0 + (s3 - 2 * s2 + s) * m0 + (-2 * s3 + 3 * s2) * y1 + (s3 - s2) * m1
    }

    private inline fun tangent(k: Int, get: (Pose) -> Float): Float {
        val n = frames.size
        val last = n - 1
        // Secant slopes either side of knot k (knots are uniformly spaced, spacing = 1).
        val dPrev: Float
        val dNext: Float
        if (cyclic) {
            // Closed loop: the last keyframe repeats the first, so wrap using differences only
            // (robust to the ±360° offsets introduced by unwrapping).
            dPrev = if (k == 0) get(frames[last]) - get(frames[last - 1]) else get(frames[k]) - get(frames[k - 1])
            dNext = if (k == last) get(frames[1]) - get(frames[0]) else get(frames[k + 1]) - get(frames[k])
            return (dPrev + dNext) / 2f
        }
        if (k == 0) return get(frames[1]) - get(frames[0])
        if (k == last) return get(frames[last]) - get(frames[last - 1])
        dPrev = get(frames[k]) - get(frames[k - 1])
        dNext = get(frames[k + 1]) - get(frames[k])
        // Monotone: flat at local extrema, otherwise the harmonic mean of the secants.
        if (dPrev * dNext <= 0f) return 0f
        return 2f * dPrev * dNext / (dPrev + dNext)
    }
}
