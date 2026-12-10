package com.repwise.app.animation.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Model space: x to the right, y up, the floor at y = 0, a standing adult ≈ 0.95 units tall.
 * Side-view figures face +x (right).
 *
 * Angle conventions (degrees):
 * - Limb angles (upper arm, forearm, thigh, shin) are ABSOLUTE and measured from straight down;
 *   positive rotates toward the direction the figure faces. 0 = hanging down, 90 = pointing
 *   forward, 180 = pointing up, -90 = pointing backward.
 * - Torso angle is measured from straight UP (hip → neck); positive = leaning forward.
 *   0 = upright, 90 = bent over horizontally (face down), -90 = lying on the back.
 *
 * In FRONT view the same fields describe a symmetric figure facing the viewer: limb angles are
 * abduction angles away from the midline (mirrored for the left side).
 */
data class Vec2(val x: Float, val y: Float) {
    operator fun plus(o: Vec2) = Vec2(x + o.x, y + o.y)
    operator fun minus(o: Vec2) = Vec2(x - o.x, y - o.y)
    operator fun times(s: Float) = Vec2(x * s, y * s)
    fun length(): Float = kotlin.math.sqrt(x * x + y * y)
}

enum class FigureView { SIDE, FRONT }

enum class Joint {
    HIP, NECK, HEAD, SHOULDER, ELBOW, HAND, KNEE, ANKLE, TOE,
    ELBOW_FAR, HAND_FAR, KNEE_FAR, ANKLE_FAR, TOE_FAR,
}

data class Pose(
    val torso: Float,
    val upperArm: Float,
    val forearm: Float,
    val thigh: Float,
    val shin: Float,
    val upperArmFar: Float? = null,
    val forearmFar: Float? = null,
    val thighFar: Float? = null,
    val shinFar: Float? = null,
    /** Absolute foot angle: 0 = flat, toes pointing forward; + = toes pointing down (plantar flexion). */
    val foot: Float = 0f,
    val footFar: Float? = null,
)

object Body {
    const val TORSO = 0.30f
    const val NECK = 0.045f
    const val HEAD_R = 0.058f
    const val UPPER_ARM = 0.165f
    const val FOREARM = 0.155f
    const val THIGH = 0.245f
    const val SHIN = 0.235f
    const val FOOT = 0.085f
    const val ANKLE_HEIGHT = 0.035f
    /** Shoulder sits slightly below the neck base along the torso. */
    const val SHOULDER_DROP = 0.03f
}

/** Where the figure is pinned in the world. The FK result is translated so [joint] lands on (x, y). */
data class Anchor(val joint: Joint, val x: Float, val y: Float)

private fun rad(deg: Float): Double = deg * PI / 180.0

/** Unit vector for a limb angle measured from straight down, + toward facing direction. */
fun limbDir(deg: Float): Vec2 = Vec2(sin(rad(deg)).toFloat(), -cos(rad(deg)).toFloat())

/** Unit vector for the torso (hip → neck) measured from straight up, + = forward. */
fun torsoDir(deg: Float): Vec2 = Vec2(sin(rad(deg)).toFloat(), cos(rad(deg)).toFloat())

object Kinematics {

    fun solve(pose: Pose, anchor: Anchor, view: FigureView = FigureView.SIDE): Map<Joint, Vec2> {
        val raw = if (view == FigureView.SIDE) solveSide(pose) else solveFront(pose)
        val pin = raw.getValue(anchor.joint)
        val shift = Vec2(anchor.x - pin.x, anchor.y - pin.y)
        return raw.mapValues { it.value + shift }
    }

    private fun solveSide(p: Pose): Map<Joint, Vec2> {
        val hip = Vec2(0f, 0f)
        val tDir = torsoDir(p.torso)
        val neck = hip + tDir * Body.TORSO
        val head = neck + tDir * (Body.NECK + Body.HEAD_R)
        val shoulder = neck - tDir * Body.SHOULDER_DROP
        val elbow = shoulder + limbDir(p.upperArm) * Body.UPPER_ARM
        val hand = elbow + limbDir(p.forearm) * Body.FOREARM
        val elbowFar = shoulder + limbDir(p.upperArmFar ?: p.upperArm) * Body.UPPER_ARM
        val handFar = elbowFar + limbDir(p.forearmFar ?: p.forearm) * Body.FOREARM
        val knee = hip + limbDir(p.thigh) * Body.THIGH
        val ankle = knee + limbDir(p.shin) * Body.SHIN
        val toe = ankle + limbDir(90f - p.foot) * Body.FOOT
        val kneeFar = hip + limbDir(p.thighFar ?: p.thigh) * Body.THIGH
        val shinFar = p.shinFar ?: p.shin
        val ankleFar = kneeFar + limbDir(shinFar) * Body.SHIN
        val toeFar = ankleFar + limbDir(90f - (p.footFar ?: p.foot)) * Body.FOOT
        return mapOf(
            Joint.HIP to hip, Joint.NECK to neck, Joint.HEAD to head, Joint.SHOULDER to shoulder,
            Joint.ELBOW to elbow, Joint.HAND to hand, Joint.ELBOW_FAR to elbowFar, Joint.HAND_FAR to handFar,
            Joint.KNEE to knee, Joint.ANKLE to ankle, Joint.TOE to toe,
            Joint.KNEE_FAR to kneeFar, Joint.ANKLE_FAR to ankleFar, Joint.TOE_FAR to toeFar,
        )
    }

    /** Front view: "near" = figure's left side drawn on viewer's right (+x); "far" mirrored. */
    private fun solveFront(p: Pose): Map<Joint, Vec2> {
        val hipCenter = Vec2(0f, 0f)
        val neck = hipCenter + Vec2(0f, Body.TORSO)
        val head = neck + Vec2(0f, Body.NECK + Body.HEAD_R)
        val shoulderHalf = 0.09f
        val hipHalf = 0.055f
        val shoulderR = neck + Vec2(shoulderHalf, -Body.SHOULDER_DROP)
        val shoulderL = neck + Vec2(-shoulderHalf, -Body.SHOULDER_DROP)
        val elbowR = shoulderR + limbDir(p.upperArm) * Body.UPPER_ARM
        val handR = elbowR + limbDir(p.forearm) * Body.FOREARM
        val mirror = { v: Vec2 -> Vec2(-v.x, v.y) }
        val elbowL = shoulderL + mirror(limbDir(p.upperArmFar ?: p.upperArm)) * Body.UPPER_ARM
        val handL = elbowL + mirror(limbDir(p.forearmFar ?: p.forearm)) * Body.FOREARM
        val hipR = hipCenter + Vec2(hipHalf, 0f)
        val hipL = hipCenter + Vec2(-hipHalf, 0f)
        val kneeR = hipR + limbDir(p.thigh) * Body.THIGH
        val ankleR = kneeR + limbDir(p.shin) * Body.SHIN
        val kneeL = hipL + mirror(limbDir(p.thighFar ?: p.thigh)) * Body.THIGH
        val ankleL = kneeL + mirror(limbDir(p.shinFar ?: p.shin)) * Body.SHIN
        return mapOf(
            Joint.HIP to hipCenter, Joint.NECK to neck, Joint.HEAD to head,
            Joint.SHOULDER to shoulderR, Joint.ELBOW to elbowR, Joint.HAND to handR,
            Joint.ELBOW_FAR to elbowL, Joint.HAND_FAR to handL,
            Joint.KNEE to kneeR, Joint.ANKLE to ankleR, Joint.TOE to ankleR + Vec2(0.03f, -0.02f),
            Joint.KNEE_FAR to kneeL, Joint.ANKLE_FAR to ankleL, Joint.TOE_FAR to ankleL + Vec2(-0.03f, -0.02f),
        )
    }

    /**
     * Two-link inverse kinematics. Returns absolute limb angles (from-down convention) for the
     * first and second segment so that root + l1·dir(a1) + l2·dir(a2) reaches [target].
     * [kneeLike] = the middle joint points forward (knee); otherwise backward (elbow).
     */
    fun twoLink(root: Vec2, target: Vec2, l1: Float, l2: Float, kneeLike: Boolean): Pair<Float, Float> {
        val dx = target.x - root.x
        val dy = target.y - root.y
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
            .coerceIn(abs(l1 - l2) + 1e-4f, l1 + l2 - 1e-4f)
        val base = kotlin.math.atan2(dx.toDouble(), (-dy).toDouble())
        val cosAlpha = ((l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist)).toDouble().coerceIn(-1.0, 1.0)
        val alpha = kotlin.math.acos(cosAlpha)
        val a1 = if (kneeLike) base + alpha else base - alpha
        val mid = Vec2(root.x + l1 * sin(a1).toFloat(), root.y - l1 * cos(a1).toFloat())
        val a2 = kotlin.math.atan2((target.x - mid.x).toDouble(), (-(target.y - mid.y)).toDouble())
        val d1 = Math.toDegrees(a1).toFloat()
        var d2 = Math.toDegrees(a2).toFloat()
        // Express the second angle so that (a2 - a1) is a valid flexion for this joint type.
        if (kneeLike) {
            while (d2 > d1 + 10f) d2 -= 360f
            while (d2 <= d1 - 190f) d2 += 360f
        } else {
            while (d2 < d1 - 10f) d2 += 360f
            while (d2 >= d1 + 190f) d2 -= 360f
        }
        return Pair(d1, d2)
    }

    /** Re-solves only the near arm so its hand lands on [target]. */
    fun nearArmTo(p: Pose, anchor: Anchor, target: Vec2): Pose {
        val sh = solve(p, anchor).getValue(Joint.SHOULDER)
        val (a1, a2) = twoLink(sh, target, Body.UPPER_ARM, Body.FOREARM, kneeLike = false)
        return p.copy(
            upperArm = a1, forearm = a2,
            upperArmFar = p.upperArmFar ?: p.upperArm, forearmFar = p.forearmFar ?: p.forearm,
        )
    }

    /** Arm angles that put the shoulder at [shoulder] when the hand is fixed at [hand]. */
    fun armFromShoulder(shoulder: Vec2, hand: Vec2): Pair<Float, Float> =
        twoLink(shoulder, hand, Body.UPPER_ARM, Body.FOREARM, kneeLike = false)

    /** Shifts every angle of [p] by multiples of 360° so it is within 180° of [ref] (continuous interpolation). */
    fun unwrapTo(p: Pose, ref: Pose): Pose {
        fun u(v: Float, r: Float): Float { var x = v; while (x - r > 180f) x -= 360f; while (x - r < -180f) x += 360f; return x }
        fun un(v: Float?, r: Float?, rf: Float): Float? = v?.let { u(it, r ?: rf) }
        return p.copy(
            torso = u(p.torso, ref.torso), upperArm = u(p.upperArm, ref.upperArm), forearm = u(p.forearm, ref.forearm),
            thigh = u(p.thigh, ref.thigh), shin = u(p.shin, ref.shin),
            upperArmFar = un(p.upperArmFar, ref.upperArmFar, ref.upperArm),
            forearmFar = un(p.forearmFar, ref.forearmFar, ref.forearm),
            thighFar = un(p.thighFar, ref.thighFar, ref.thigh),
            shinFar = un(p.shinFar, ref.shinFar, ref.shin),
        )
    }

    /** Re-solves the far leg so its ankle lands on [target] (world space). Anchor must not be on the far leg. */
    fun farLegTo(p: Pose, anchor: Anchor, target: Vec2): Pose {
        val hip = solve(p, anchor).getValue(Joint.HIP)
        val (a1, a2) = twoLink(hip, target, Body.THIGH, Body.SHIN, kneeLike = true)
        return p.copy(thighFar = a1, shinFar = a2)
    }

    /** Re-solves the near leg so its ankle lands on [target]. Anchor must not be on the near leg. */
    fun nearLegTo(p: Pose, anchor: Anchor, target: Vec2): Pose {
        val hip = solve(p, anchor).getValue(Joint.HIP)
        val (a1, a2) = twoLink(hip, target, Body.THIGH, Body.SHIN, kneeLike = true)
        return p.copy(thigh = a1, shin = a2)
    }

    /** Re-solves both legs (near + far share angles) so the ankles land on [target]. */
    fun legsTo(p: Pose, anchor: Anchor, target: Vec2): Pose {
        val hip = solve(p, anchor).getValue(Joint.HIP)
        val (a1, a2) = twoLink(hip, target, Body.THIGH, Body.SHIN, kneeLike = true)
        return p.copy(thigh = a1, shin = a2, thighFar = null, shinFar = null)
    }

    /** Re-solves the far arm so its hand lands on [target]. */
    fun farArmTo(p: Pose, anchor: Anchor, target: Vec2): Pose {
        val sh = solve(p, anchor).getValue(Joint.SHOULDER)
        val (a1, a2) = twoLink(sh, target, Body.UPPER_ARM, Body.FOREARM, kneeLike = false)
        return p.copy(upperArmFar = a1, forearmFar = a2)
    }

    /** Re-solves both arms so the hands land on [target]. Anchor must not be on the arm. */
    fun armsTo(p: Pose, anchor: Anchor, target: Vec2): Pose {
        val sh = solve(p, anchor).getValue(Joint.SHOULDER)
        val (a1, a2) = twoLink(sh, target, Body.UPPER_ARM, Body.FOREARM, kneeLike = false)
        return p.copy(upperArm = a1, forearm = a2, upperArmFar = null, forearmFar = null)
    }

    fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    private fun lerpN(a: Float?, b: Float?, fa: Float, fb: Float, t: Float): Float? =
        if (a == null && b == null) null else lerp(a ?: fa, b ?: fb, t)

    fun interpolate(a: Pose, b: Pose, t: Float): Pose = Pose(
        torso = lerp(a.torso, b.torso, t),
        upperArm = lerp(a.upperArm, b.upperArm, t),
        forearm = lerp(a.forearm, b.forearm, t),
        thigh = lerp(a.thigh, b.thigh, t),
        shin = lerp(a.shin, b.shin, t),
        upperArmFar = lerpN(a.upperArmFar, b.upperArmFar, a.upperArm, b.upperArm, t),
        forearmFar = lerpN(a.forearmFar, b.forearmFar, a.forearm, b.forearm, t),
        thighFar = lerpN(a.thighFar, b.thighFar, a.thigh, b.thigh, t),
        shinFar = lerpN(a.shinFar, b.shinFar, a.shin, b.shin, t),
        foot = lerp(a.foot, b.foot, t),
        footFar = lerpN(a.footFar, b.footFar, a.foot, b.foot, t),
    )

    /** Smooth sine in-out easing. */
    fun ease(t: Float): Float = (0.5 - 0.5 * cos(PI * t.coerceIn(0f, 1f))).toFloat()

    // --- Joint-limit checks used by tests and debug tooling -----------------------------------

    /** Knee flexion in degrees (0 = straight). Valid range ~0..160. */
    fun kneeFlexion(thigh: Float, shin: Float) = thigh - shin

    /** Elbow flexion in degrees (0 = straight). Anatomical max ≈ 150; side-view projection of wide grips can read up to ~165. */
    fun elbowFlexion(upperArm: Float, forearm: Float) = forearm - upperArm

    /** Hip flexion relative to the torso; standing = 0, deep squat ≈ 130–145. */
    fun hipFlexion(torso: Float, thigh: Float) = torso + thigh

    /** Shoulder flexion relative to the torso; arm overhead = 180, arm behind torso < 0. */
    fun shoulderFlexion(torso: Float, upperArm: Float) = torso + upperArm

    /** Normalises an angle into (-175, 185]. */
    private fun norm(a: Float): Float { var x = a; while (x > 185f) x -= 360f; while (x <= -175f) x += 360f; return x }

    fun limitViolations(p: Pose, view: FigureView): List<String> {
        if (view == FigureView.FRONT) {
            return buildList {
                if (p.upperArm !in -25f..185f) add("front arm abduction ${p.upperArm}")
                if (abs(p.forearm - p.upperArm) > 150f) add("front elbow ${p.forearm - p.upperArm}")
            }
        }
        val out = mutableListOf<String>()
        fun check(name: String, v: Float, range: ClosedFloatingPointRange<Float>) {
            if (v !in range) out += "$name=${"%.0f".format(v)} outside ${range.start.toInt()}..${range.endInclusive.toInt()}"
        }
        check("knee", kneeFlexion(p.thigh, p.shin), -3f..160f)
        check("kneeFar", kneeFlexion(p.thighFar ?: p.thigh, p.shinFar ?: p.shin), -3f..160f)
        check("elbow", elbowFlexion(p.upperArm, p.forearm), -3f..168f)
        check("elbowFar", elbowFlexion(p.upperArmFar ?: p.upperArm, p.forearmFar ?: p.forearm), -3f..168f)
        check("hip", hipFlexion(p.torso, p.thigh), -40f..150f)
        check("hipFar", hipFlexion(p.torso, p.thighFar ?: p.thigh), -40f..150f)
        check("shoulder", norm(shoulderFlexion(p.torso, p.upperArm)), -75f..185f)
        check("shoulderFar", norm(shoulderFlexion(p.torso, p.upperArmFar ?: p.upperArm)), -75f..185f)
        return out
    }
}
