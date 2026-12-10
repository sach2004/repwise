package com.repwise.app.content.exercise

import com.repwise.app.animation.model.Anchor
import com.repwise.app.animation.model.Joint
import com.repwise.app.animation.model.Kinematics
import com.repwise.app.animation.model.Pose
import com.repwise.app.animation.model.Prop
import com.repwise.app.animation.model.Vec2

/** Small authoring helpers so contact points are solved, not hand-tuned. */
internal object M {
    fun v(x: Float, y: Float) = Vec2(x, y)

    fun farLeg(p: Pose, a: Anchor, x: Float, y: Float) = Kinematics.farLegTo(p, a, Vec2(x, y))
    fun legs(p: Pose, a: Anchor, x: Float, y: Float) = Kinematics.legsTo(p, a, Vec2(x, y))
    fun nearLeg(p: Pose, a: Anchor, x: Float, y: Float) = Kinematics.nearLegTo(p, a, Vec2(x, y))
    fun arms(p: Pose, a: Anchor, x: Float, y: Float) = Kinematics.armsTo(p, a, Vec2(x, y))
    fun farArm(p: Pose, a: Anchor, x: Float, y: Float) = Kinematics.farArmTo(p, a, Vec2(x, y))

    fun nearArm(p: Pose, a: Anchor, x: Float, y: Float) = Kinematics.nearArmTo(p, a, Vec2(x, y))

    /** Sets the arms so that, with the hand anchored at [a], the shoulder sits at (sx, sy). */
    fun shoulderAt(p: Pose, a: Anchor, sx: Float, sy: Float): Pose {
        val (u, f) = Kinematics.armFromShoulder(Vec2(sx, sy), Vec2(a.x, a.y))
        return p.copy(upperArm = u, forearm = f, upperArmFar = null, forearmFar = null)
    }

    /**
     * Finds the torso angle in [lo, hi] for which [joint] ends at height [targetY]
     * (bisection), e.g. so a push-up's feet stay on the floor while the hands are anchored.
     */
    fun solveTorso(a: Anchor, joint: Joint, targetY: Float, lo: Float, hi: Float, build: (Float) -> Pose): Pose {
        fun f(t: Float) = at(build(t), a, joint).y - targetY
        var l = lo; var h = hi
        var fl = f(l); val fh = f(h)
        if (fl * fh > 0f) return build(if (kotlin.math.abs(fl) < kotlin.math.abs(fh)) l else h)
        repeat(40) {
            val m = (l + h) / 2f
            val fm = f(m)
            if (fl * fm <= 0f) h = m else { l = m; fl = fm }
        }
        return build((l + h) / 2f)
    }

    /** A point on the torso: [frac] from hip (0) to neck (1), pushed [front] units toward the chest side. */
    fun torsoPoint(p: Pose, a: Anchor, frac: Float, front: Float): Vec2 {
        val j = Kinematics.solve(p, a)
        val hip = j.getValue(Joint.HIP); val neck = j.getValue(Joint.NECK)
        val d = neck - hip
        val len = d.length()
        // Chest side = torso direction rotated clockwise (figure faces +x).
        val n = Vec2(d.y / len, -d.x / len)
        return hip + d * frac + n * front
    }

    /** World position of a joint for a pose. */
    fun at(p: Pose, a: Anchor, j: Joint): Vec2 = Kinematics.solve(p, a).getValue(j)

    /** A guide rail running through a joint's start and end positions, extended at both ends and offset. */
    fun railAlong(j: Joint, a: Anchor, p0: Pose, p1: Pose, ext: Float = 0.12f, dx: Float = 0f, dy: Float = 0f): Prop.Rail {
        val s = at(p0, a, j)
        val e = at(p1, a, j)
        val d = e - s
        val len = d.length().coerceAtLeast(1e-3f)
        val u = d * (1f / len)
        val s2 = s - u * ext
        val e2 = e + u * ext
        return Prop.Rail(s2.x + dx, s2.y + dy, e2.x + dx, e2.y + dy)
    }
}
