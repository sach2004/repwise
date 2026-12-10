package com.repwise.app.content.exercise

import com.repwise.app.animation.model.Anchor
import com.repwise.app.animation.model.Body
import com.repwise.app.animation.model.Joint
import com.repwise.app.animation.model.Motion
import com.repwise.app.animation.model.Pose
import com.repwise.app.animation.model.Prop
import com.repwise.app.domain.model.Equipment.*
import com.repwise.app.domain.model.Limitation
import com.repwise.app.domain.model.MovementPattern
import com.repwise.app.domain.model.Muscle.*
import kotlin.math.cos
import kotlin.math.sin

private const val G = Body.ANKLE_HEIGHT
private val standA = Anchor(Joint.ANKLE, 0f, G)

private val curlDown = Pose(torso = 0f, upperArm = 2f, forearm = 4f, thigh = 0f, shin = 0f)
private val curlUp = Pose(torso = 0f, upperArm = 12f, forearm = 142f, thigh = 0f, shin = 0f)

private val inclineCurlA = Anchor(Joint.HIP, 0f, 0.30f)
private val inclineCurlDown = M.legs(Pose(torso = -45f, upperArm = -4f, forearm = -4f, thigh = 90f, shin = 0f), inclineCurlA, 0.26f, G)
private val inclineCurlUp = inclineCurlDown.copy(upperArm = 0f, forearm = 128f)

private val skullA = Anchor(Joint.HIP, 0f, 0.31f)
private val skullBase = M.legs(Pose(torso = -90f, upperArm = 192f, forearm = 192f, thigh = 80f, shin = -10f), skullA, 0.22f, G)
private val skullDown = skullBase.copy(forearm = 192f + 128f)

private val plankA = Anchor(Joint.ELBOW, 0.16f, 0.02f)
private val plankPose = M.solveTorso(plankA, Joint.ANKLE, 0.045f, 60f, 89f) {
    Pose(torso = it, upperArm = 0f, forearm = 90f, thigh = -it, shin = -it, foot = 75f)
}
private val plankBreath = plankPose.copy(torso = plankPose.torso + 0.8f, thigh = plankPose.thigh - 0.8f, shin = plankPose.shin - 0.8f)

private val deadBugA = Anchor(Joint.HIP, 0f, 0.06f)
private val deadBugStart = Pose(torso = -90f, upperArm = 180f, forearm = 180f, thigh = 180f, shin = 90f)
private val deadBugReach = deadBugStart.copy(upperArm = 262f, forearm = 262f, upperArmFar = 180f, forearmFar = 180f, thighFar = 98f, shinFar = 96f)

private val hangA = Anchor(Joint.HAND, 0.02f, 1.10f)
private val hangDown = Pose(torso = -3f, upperArm = 178f, forearm = 178f, thigh = 8f, shin = -22f, foot = 50f)
private val hangUp = Pose(torso = -12f, upperArm = 170f, forearm = 170f, thigh = 110f, shin = 15f, foot = 40f)

private val crunchCableA = Anchor(Joint.KNEE, 0f, 0.04f)
private fun cableCrunch(torso: Float): Pose {
    val base = Pose(torso = torso, upperArm = 0f, forearm = 0f, thigh = 0f, shin = -90f, foot = 0f)
    val head = M.at(base, crunchCableA, Joint.HEAD)
    return M.arms(base, crunchCableA, head.x + 0.07f, head.y - 0.03f)
}

private val crunchA = Anchor(Joint.HIP, 0f, 0.05f)
private fun crunch(torso: Float): Pose {
    val base = M.legs(Pose(torso = torso, upperArm = 0f, forearm = 0f, thigh = 120f, shin = -20f), crunchA, 0.28f, G)
    val chest = M.torsoPoint(base, crunchA, 0.8f, 0.05f)
    return M.arms(base, crunchA, chest.x, chest.y)
}

private val walkA = Anchor(Joint.HIP, 0f, 0.51f)
private val walkA1 = Pose(torso = 4f, upperArm = -22f, forearm = 0f, thigh = 24f, shin = 8f, foot = -6f,
    upperArmFar = 22f, forearmFar = 48f, thighFar = -16f, shinFar = -40f, footFar = 30f)
private val walkA2 = Pose(torso = 4f, upperArm = 22f, forearm = 48f, thigh = -16f, shin = -40f, foot = 30f,
    upperArmFar = -22f, forearmFar = 0f, thighFar = 24f, shinFar = 8f, footFar = -6f)

private val bikeA = Anchor(Joint.HIP, 0f, 0.55f)
private const val CRANK_X = 0.13f
private const val CRANK_Y = 0.21f
private const val CRANK_R = 0.085f
private fun bikeFrame(deg: Float): Pose {
    val r = Math.toRadians(deg.toDouble())
    val near = M.v(CRANK_X + CRANK_R * cos(r).toFloat(), CRANK_Y + CRANK_R * sin(r).toFloat())
    val far = M.v(CRANK_X - CRANK_R * cos(r).toFloat(), CRANK_Y - CRANK_R * sin(r).toFloat())
    var p = Pose(torso = 28f, upperArm = 60f, forearm = 70f, thigh = 60f, shin = -10f, foot = 10f)
    p = M.nearLeg(p, bikeA, near.x, near.y)
    p = M.farLeg(p, bikeA, far.x, far.y)
    return M.arms(p, bikeA, 0.36f, 0.78f)
}

internal val armsCoreCardioExercises = listOf(
    // ---------------- Biceps ----------------
    Exercise(
        id = "barbell_curl", name = "Barbell Curl", pattern = MovementPattern.ELBOW_FLEXION,
        primary = listOf(BICEPS), secondary = listOf(FOREARMS),
        equipment = setOf(BARBELL), loadType = LoadType.BARBELL, isCompound = false, difficulty = 1,
        stress = setOf(Limitation.WRIST, Limitation.ELBOW),
        setup = listOf("Stand tall holding the bar with an underhand grip, hands shoulder-width.", "Elbows at your sides."),
        steps = listOf("Curl the bar up by bending the elbows, keeping upper arms still.", "Squeeze at the top.", "Lower slowly to straight arms."),
        mistakes = listOf("Swinging the hips", "Elbows drifting far forward", "Dropping the bar on the way down"),
        breathing = "Exhale as you curl, inhale as you lower.",
        safety = listOf("An EZ bar is kinder to wrists if a straight bar is uncomfortable."),
        easierIds = listOf("db_curl"), harderIds = emptyList(),
        motion = Motion(anchor = Joint.ANKLE, anchorX = standA.x, anchorY = standA.y, keyframes = listOf(curlDown, curlUp),
            props = listOf(Prop.Barbell(at = Joint.HAND)), trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Curl", phaseBack = "Lower"),
    ),
    Exercise(
        id = "db_curl", name = "Dumbbell Curl", pattern = MovementPattern.ELBOW_FLEXION,
        primary = listOf(BICEPS), secondary = listOf(FOREARMS),
        equipment = setOf(DUMBBELLS), loadType = LoadType.DUMBBELL, isCompound = false, difficulty = 1,
        setup = listOf("Stand with a dumbbell in each hand, palms facing forward.", "Elbows by your sides."),
        steps = listOf("Curl both dumbbells up without moving your upper arms.", "Squeeze at the top.", "Lower slowly until your arms are straight."),
        mistakes = listOf("Swinging", "Cutting the bottom of the rep short", "Shrugging"),
        breathing = "Exhale up, inhale down.",
        safety = listOf("Alternate arms if you find yourself swinging."),
        easierIds = listOf("cable_curl"), harderIds = listOf("incline_db_curl"),
        motion = Motion(anchor = Joint.ANKLE, anchorX = standA.x, anchorY = standA.y, keyframes = listOf(curlDown, curlUp),
            props = listOf(Prop.Dumbbell()), trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Curl", phaseBack = "Lower"),
    ),
    Exercise(
        id = "hammer_curl", name = "Hammer Curl", pattern = MovementPattern.ELBOW_FLEXION,
        primary = listOf(BICEPS, FOREARMS), equipment = setOf(DUMBBELLS), loadType = LoadType.DUMBBELL,
        isCompound = false, difficulty = 1,
        setup = listOf("Hold dumbbells with palms facing each other (neutral grip)."),
        steps = listOf("Curl the dumbbells up keeping the thumbs on top.", "Pause briefly.", "Lower under control."),
        mistakes = listOf("Swinging", "Elbows flaring", "Rushing the lowering"),
        breathing = "Exhale up, inhale down.",
        safety = listOf("Good option if regular curls irritate your wrists."),
        easierIds = emptyList(), harderIds = emptyList(),
        motion = Motion(anchor = Joint.ANKLE, anchorX = standA.x, anchorY = standA.y, keyframes = listOf(curlDown, curlUp),
            props = listOf(Prop.Dumbbell()), trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Curl", phaseBack = "Lower"),
    ),
    Exercise(
        id = "incline_db_curl", name = "Incline Dumbbell Curl", pattern = MovementPattern.ELBOW_FLEXION,
        primary = listOf(BICEPS), equipment = setOf(DUMBBELLS, BENCH), loadType = LoadType.DUMBBELL,
        isCompound = false, difficulty = 2, stress = setOf(Limitation.SHOULDER),
        setup = listOf("Set the bench to about 45° and lie back with arms hanging straight down.", "Palms forward."),
        steps = listOf("Curl the dumbbells up keeping the upper arms pointing at the floor.", "Squeeze at the top.", "Lower all the way to a full stretch."),
        mistakes = listOf("Bringing the elbows forward", "Lifting the head and shoulders off the bench", "Going too heavy"),
        breathing = "Exhale up, inhale down.",
        safety = listOf("The stretched position is intense — start lighter than your standing curl."),
        easierIds = listOf("db_curl"), harderIds = emptyList(),
        motion = Motion(anchor = Joint.HIP, anchorX = inclineCurlA.x, anchorY = inclineCurlA.y, keyframes = listOf(inclineCurlDown, inclineCurlUp),
            props = listOf(Prop.Bench(-0.10f, 0.15f, 0.27f, backrestDeg = 45f, backX = -0.06f, backLength = 0.45f), Prop.Dumbbell()),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE), phaseOut = "Curl", phaseBack = "Lower"),
    ),
    Exercise(
        id = "cable_curl", name = "Cable Curl", pattern = MovementPattern.ELBOW_FLEXION,
        primary = listOf(BICEPS), secondary = listOf(FOREARMS), equipment = setOf(CABLE), loadType = LoadType.CABLE,
        isCompound = false, difficulty = 1,
        setup = listOf("Attach a straight bar or rope to the low pulley.", "Stand facing the stack, a small step back."),
        steps = listOf("Curl the handle up keeping elbows at your sides.", "Squeeze at the top.", "Lower slowly to straight arms."),
        mistakes = listOf("Leaning back", "Elbows drifting forward", "Short range"),
        breathing = "Exhale up, inhale down.",
        safety = listOf("Constant tension makes these good for higher reps."),
        easierIds = emptyList(), harderIds = listOf("barbell_curl"),
        motion = Motion(anchor = Joint.ANKLE, anchorX = standA.x, anchorY = standA.y,
            keyframes = listOf(curlDown.copy(upperArm = 6f, forearm = 16f), curlUp.copy(upperArm = 14f, forearm = 144f)),
            props = listOf(Prop.Cable(0.30f, 0.05f)), trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Curl", phaseBack = "Lower"),
    ),
    // ---------------- Triceps ----------------
    Exercise(
        id = "triceps_pushdown", name = "Triceps Pushdown", pattern = MovementPattern.ELBOW_EXTENSION,
        primary = listOf(TRICEPS), equipment = setOf(CABLE), loadType = LoadType.CABLE,
        isCompound = false, difficulty = 1, stress = setOf(Limitation.ELBOW),
        setup = listOf("Attach a rope or bar to the high pulley.", "Stand close, slight forward lean, elbows pinned to your sides."),
        steps = listOf("Push the handle down until your arms are straight.", "Pause and squeeze the triceps.", "Let the forearms rise until just above parallel."),
        mistakes = listOf("Elbows drifting forward and back", "Using body weight to push", "Letting the hands go too high"),
        breathing = "Exhale as you push, inhale as you return.",
        safety = listOf("Keep wrists straight."),
        easierIds = emptyList(), harderIds = listOf("overhead_cable_triceps"),
        motion = Motion(anchor = Joint.ANKLE, anchorX = standA.x, anchorY = standA.y,
            keyframes = listOf(
                Pose(torso = 12f, upperArm = 4f, forearm = 108f, thigh = 8f, shin = -4f),
                Pose(torso = 12f, upperArm = 4f, forearm = 6f, thigh = 8f, shin = -4f),
            ),
            props = listOf(Prop.Cable(0.16f, 1.06f)), trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Push", phaseBack = "Return"),
    ),
    Exercise(
        id = "overhead_cable_triceps", name = "Overhead Cable Triceps Extension", pattern = MovementPattern.ELBOW_EXTENSION,
        primary = listOf(TRICEPS), equipment = setOf(CABLE), loadType = LoadType.CABLE,
        isCompound = false, difficulty = 2, stress = setOf(Limitation.ELBOW, Limitation.SHOULDER),
        setup = listOf("Attach a rope at about chest height. Face away from the stack, rope over your head.", "Staggered stance, slight forward lean, elbows up by your head."),
        steps = listOf("Extend your elbows to push the rope forward and up until arms are straight.", "Keep the upper arms still.", "Return slowly until you feel a deep stretch in the back of the arms."),
        mistakes = listOf("Elbows flaring wide", "Arching the lower back", "Moving the upper arms"),
        breathing = "Exhale as you extend, inhale as you return.",
        safety = listOf("Go lighter than pushdowns — the stretched position loads the elbow more."),
        easierIds = listOf("triceps_pushdown"), harderIds = emptyList(),
        motion = Motion(anchor = Joint.ANKLE, anchorX = 0.04f, anchorY = G,
            keyframes = listOf(
                Pose(torso = 18f, upperArm = 152f, forearm = 152f + 132f, thigh = 10f, shin = -4f),
                Pose(torso = 18f, upperArm = 152f, forearm = 158f, thigh = 10f, shin = -4f),
            ),
            props = listOf(Prop.Cable(-0.42f, 0.62f)), trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Extend", phaseBack = "Return"),
    ),
    Exercise(
        id = "db_overhead_triceps", name = "Dumbbell Overhead Triceps Extension", pattern = MovementPattern.ELBOW_EXTENSION,
        primary = listOf(TRICEPS), equipment = setOf(DUMBBELLS), loadType = LoadType.DUMBBELL,
        isCompound = false, difficulty = 1, stress = setOf(Limitation.ELBOW, Limitation.SHOULDER),
        setup = listOf("Hold one dumbbell overhead with both hands cupping the top plate.", "Stand or sit tall, ribs down."),
        steps = listOf("Lower the dumbbell behind your head by bending your elbows.", "Keep elbows pointing up.", "Extend back to straight arms."),
        mistakes = listOf("Elbows splaying out", "Arching the lower back", "Shallow range"),
        breathing = "Inhale as you lower, exhale as you extend.",
        safety = listOf("Grip the dumbbell securely — it passes behind your head."),
        easierIds = listOf("triceps_pushdown"), harderIds = emptyList(),
        motion = Motion(anchor = Joint.ANKLE, anchorX = standA.x, anchorY = standA.y,
            keyframes = listOf(
                Pose(torso = 0f, upperArm = 172f, forearm = 176f, thigh = 0f, shin = 0f),
                Pose(torso = 0f, upperArm = 168f, forearm = 168f + 132f, thigh = 0f, shin = 0f),
            ),
            props = listOf(Prop.Dumbbell(alsoFar = false)), trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Extend", startsAtTop = true),
    ),
    Exercise(
        id = "skull_crusher", name = "Lying Triceps Extension", pattern = MovementPattern.ELBOW_EXTENSION,
        primary = listOf(TRICEPS), equipment = setOf(BARBELL, BENCH), loadType = LoadType.BARBELL,
        isCompound = false, difficulty = 2, stress = setOf(Limitation.ELBOW),
        setup = listOf("Lie on a flat bench holding a bar (EZ bar if you have one) over your chest, arms straight.", "Tilt your arms slightly back toward your head."),
        steps = listOf("Bend only at the elbows to lower the bar toward your forehead or just behind your head.", "Keep upper arms still.", "Extend back to the start."),
        mistakes = listOf("Elbows flaring out", "Upper arms swinging", "Going too heavy and losing control near the face"),
        breathing = "Inhale as you lower, exhale as you extend.",
        safety = listOf("Lower slowly — the bar travels toward your head. Use dumbbells if unsure."),
        easierIds = listOf("triceps_pushdown"), harderIds = emptyList(),
        motion = Motion(anchor = Joint.HIP, anchorX = skullA.x, anchorY = skullA.y, keyframes = listOf(skullBase, skullDown),
            props = listOf(Prop.Bench(-0.44f, 0.10f, 0.255f), Prop.Barbell(at = Joint.HAND, plateRadius = 0.08f)),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE), phaseOut = "Lower", phaseBack = "Extend", startsAtTop = true),
    ),
    // ---------------- Core ----------------
    Exercise(
        id = "plank", name = "Forearm Plank", pattern = MovementPattern.CORE_STABILITY,
        primary = listOf(ABS), secondary = listOf(OBLIQUES, GLUTES),
        equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT, isCompound = false, difficulty = 1,
        setup = listOf("Forearms on the floor, elbows under shoulders.", "Legs straight, toes on the floor."),
        steps = listOf("Brace your abs and squeeze your glutes so your body forms a straight line.", "Hold without letting the hips sag or pike.", "Breathe slowly through the hold."),
        mistakes = listOf("Hips sagging toward the floor", "Hips too high", "Holding your breath"),
        breathing = "Slow, steady breaths behind a braced trunk.",
        safety = listOf("End the hold when your form breaks rather than chasing time."),
        easierIds = emptyList(), harderIds = listOf("dead_bug"),
        motion = Motion(anchor = Joint.ELBOW, anchorX = plankA.x, anchorY = plankA.y, keyframes = listOf(plankPose, plankBreath),
            trace = Joint.HIP, floorContacts = setOf(Joint.ANKLE), phaseOut = "Hold", phaseBack = "Hold",
            outSec = 2.5f, backSec = 2.5f, isometric = true),
    ),
    Exercise(
        id = "dead_bug", name = "Dead Bug", pattern = MovementPattern.CORE_STABILITY,
        primary = listOf(ABS), secondary = listOf(OBLIQUES),
        equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT, isCompound = false, difficulty = 1,
        setup = listOf("Lie on your back, arms pointing at the ceiling, hips and knees bent to 90°.", "Press your lower back gently into the floor."),
        steps = listOf("Slowly extend one arm overhead and the opposite leg out straight.", "Stop just before your lower back lifts.", "Return and switch sides."),
        mistakes = listOf("Lower back arching off the floor", "Moving fast", "Holding your breath"),
        breathing = "Exhale as you extend, inhale as you return.",
        safety = listOf("Shorten the reach if your back arches."),
        easierIds = emptyList(), harderIds = listOf("hanging_knee_raise"),
        motion = Motion(anchor = Joint.HIP, anchorX = deadBugA.x, anchorY = deadBugA.y, keyframes = listOf(deadBugStart, deadBugReach),
            trace = Joint.HAND, phaseOut = "Reach", phaseBack = "Return", outSec = 1.8f, backSec = 1.4f),
    ),
    Exercise(
        id = "hanging_knee_raise", name = "Hanging Knee Raise", pattern = MovementPattern.CORE_FLEXION,
        primary = listOf(ABS), secondary = listOf(OBLIQUES, FOREARMS),
        equipment = setOf(PULL_UP_BAR), loadType = LoadType.BODYWEIGHT, isCompound = false, difficulty = 2,
        stress = setOf(Limitation.SHOULDER),
        setup = listOf("Hang from a pull-up bar with straight arms."),
        steps = listOf("Curl your knees up toward your chest, tilting the pelvis up at the top.", "Lower slowly without swinging.", "Pause at the bottom before the next rep."),
        mistakes = listOf("Swinging for momentum", "Only lifting the thighs without curling the pelvis", "Dropping the legs"),
        breathing = "Exhale as you lift, inhale as you lower.",
        safety = listOf("Grip fatigue is normal — use straps if it limits you."),
        easierIds = listOf("dead_bug"), harderIds = emptyList(),
        motion = Motion(anchor = Joint.HAND, anchorX = hangA.x, anchorY = hangA.y, keyframes = listOf(hangDown, hangUp),
            props = listOf(Prop.FixedBar(hangA.x, hangA.y)), trace = Joint.KNEE, phaseOut = "Lift", phaseBack = "Lower"),
    ),
    Exercise(
        id = "cable_crunch", name = "Kneeling Cable Crunch", pattern = MovementPattern.CORE_FLEXION,
        primary = listOf(ABS), secondary = listOf(OBLIQUES), equipment = setOf(CABLE), loadType = LoadType.CABLE,
        isCompound = false, difficulty = 1,
        setup = listOf("Attach a rope to the high pulley and kneel facing the stack.", "Hold the rope beside your head."),
        steps = listOf("Crunch down by curling your ribs toward your hips.", "Keep your hips still — the spine does the work.", "Return slowly to a tall position."),
        mistakes = listOf("Sitting back onto the heels (hip movement)", "Pulling with the arms", "Short range"),
        breathing = "Exhale hard as you crunch, inhale as you rise.",
        safety = listOf("Move through a comfortable range for your back."),
        easierIds = listOf("crunch"), harderIds = emptyList(),
        motion = Motion(anchor = Joint.KNEE, anchorX = crunchCableA.x, anchorY = crunchCableA.y,
            keyframes = listOf(cableCrunch(12f), cableCrunch(78f)),
            props = listOf(Prop.Cable(0.26f, 1.06f)), trace = Joint.HEAD, phaseOut = "Crunch", phaseBack = "Rise"),
    ),
    Exercise(
        id = "crunch", name = "Crunch", pattern = MovementPattern.CORE_FLEXION,
        primary = listOf(ABS), equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT,
        isCompound = false, difficulty = 1,
        setup = listOf("Lie on your back, knees bent, feet flat.", "Arms crossed on your chest."),
        steps = listOf("Curl your head and shoulders off the floor by shortening the distance between ribs and hips.", "Pause.", "Lower slowly."),
        mistakes = listOf("Pulling on the neck", "Using momentum", "Sitting all the way up with the hip flexors"),
        breathing = "Exhale as you curl up, inhale as you lower.",
        safety = listOf("Keep your chin slightly tucked."),
        easierIds = emptyList(), harderIds = listOf("cable_crunch", "hanging_knee_raise"),
        motion = Motion(anchor = Joint.HIP, anchorX = crunchA.x, anchorY = crunchA.y, keyframes = listOf(crunch(-90f), crunch(-58f)),
            trace = Joint.HEAD, floorContacts = setOf(Joint.ANKLE), phaseOut = "Curl up", phaseBack = "Lower"),
    ),
    // ---------------- Cardio ----------------
    Exercise(
        id = "incline_walk", name = "Incline Walk", pattern = MovementPattern.CARDIO,
        primary = listOf(CALVES, GLUTES), secondary = listOf(QUADS, HAMSTRINGS),
        equipment = setOf(TREADMILL), loadType = LoadType.CARDIO, isCompound = false, difficulty = 1,
        setup = listOf("Start the treadmill slowly, then raise the incline (5–10% is a good start).", "Stand tall; hold the rails only for balance."),
        steps = listOf("Walk at a pace where you can talk in full sentences but feel warm (easy–moderate).", "Swing your arms naturally.", "Lower the incline and speed for the last minute to cool down."),
        mistakes = listOf("Hanging onto the rails and leaning back", "Overstriding", "Starting too steep"),
        breathing = "Breathe naturally; you should be able to hold a conversation.",
        safety = listOf("Clip the safety key to your clothing."),
        easierIds = emptyList(), harderIds = emptyList(),
        motion = Motion(anchor = Joint.HIP, anchorX = walkA.x, anchorY = walkA.y, keyframes = listOf(walkA1, walkA2, walkA1),
            props = listOf(Prop.Rail(-0.5f, 0.0f, 0.5f, 0.06f)), trace = Joint.ANKLE, phaseOut = "Step", phaseBack = "Step",
            outSec = 1.1f, backSec = 1.1f, cyclic = true),
    ),
    Exercise(
        id = "stationary_bike", name = "Stationary Bike", pattern = MovementPattern.CARDIO,
        primary = listOf(QUADS), secondary = listOf(GLUTES, CALVES, HAMSTRINGS),
        equipment = setOf(BIKE), loadType = LoadType.CARDIO, isCompound = false, difficulty = 1,
        setup = listOf("Seat height: a slight knee bend when the pedal is at the bottom.", "Handlebars at a comfortable reach."),
        steps = listOf("Pedal smoothly at an easy–moderate effort (you can still talk).", "Keep your hips steady on the saddle.", "Ease off for the final minute."),
        mistakes = listOf("Seat too low (knees bend too much)", "Rocking side to side", "Gripping the bars hard"),
        breathing = "Steady breathing; conversational pace for zone-2 work.",
        safety = listOf("Cycling interferes least with leg strength gains, so it pairs well with lifting."),
        easierIds = emptyList(), harderIds = emptyList(),
        motion = Motion(anchor = Joint.HIP, anchorX = bikeA.x, anchorY = bikeA.y,
            keyframes = listOf(bikeFrame(90f), bikeFrame(0f), bikeFrame(-90f), bikeFrame(-180f), bikeFrame(-270f)),
            props = listOf(Prop.Box(-0.08f, 0.08f, 0.52f), Prop.Crank(CRANK_X, CRANK_Y, CRANK_R)),
            trace = Joint.ANKLE, phaseOut = "Pedal", phaseBack = "Pedal", outSec = 1.0f, backSec = 1.0f, cyclic = true),
    ),
)
