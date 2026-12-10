package com.repwise.app.content.exercise

import com.repwise.app.animation.model.Anchor
import com.repwise.app.animation.model.Body
import com.repwise.app.animation.model.FigureView
import com.repwise.app.animation.model.Joint
import com.repwise.app.animation.model.Motion
import com.repwise.app.animation.model.Pose
import com.repwise.app.animation.model.Prop
import com.repwise.app.domain.model.Equipment.*
import com.repwise.app.domain.model.Limitation
import com.repwise.app.domain.model.MovementPattern
import com.repwise.app.domain.model.Muscle.*

private const val G = Body.ANKLE_HEIGHT

// ---- Pressing ------------------------------------------------------------------------------
private val benchA = Anchor(Joint.HIP, 0f, 0.31f)
private val benchBase = M.legs(Pose(torso = -90f, upperArm = 180f, forearm = 180f, thigh = 80f, shin = -10f), benchA, 0.22f, G)
private val benchTop = benchBase
private val benchBottom = benchBase.let { M.at(it, benchA, Joint.SHOULDER).let { s -> M.arms(it, benchA, s.x + 0.06f, s.y + 0.07f) } }

private val inclineA = Anchor(Joint.HIP, 0f, 0.30f)
private val inclineBase = M.legs(Pose(torso = -55f, upperArm = 180f, forearm = 180f, thigh = 85f, shin = -5f), inclineA, 0.24f, G)
private val inclineBottom = M.at(inclineBase, inclineA, Joint.SHOULDER).let { s -> M.arms(inclineBase, inclineA, s.x + 0.08f, s.y + 0.04f) }

private val chestPressA = Anchor(Joint.HIP, 0f, 0.30f)
private val chestPressBase = M.legs(Pose(torso = -10f, upperArm = 80f, forearm = 80f, thigh = 90f, shin = 0f), chestPressA, 0.25f, G)
private val chestPressIn = M.at(chestPressBase, chestPressA, Joint.SHOULDER).let { s -> M.arms(chestPressBase, chestPressA, s.x + 0.08f, s.y - 0.05f) }
private val chestPressOut = M.at(chestPressBase, chestPressA, Joint.SHOULDER).let { s -> M.arms(chestPressBase, chestPressA, s.x + 0.31f, s.y - 0.06f) }

private val pushA = Anchor(Joint.HAND, 0.18f, 0.012f)
private fun pushPose(shoulderX: Float, shoulderY: Float, torso: Float) =
    M.shoulderAt(Pose(torso = torso, upperArm = 0f, forearm = 0f, thigh = -torso, shin = -torso, foot = 70f), pushA, shoulderX, shoulderY)
private val pushTop = M.solveTorso(pushA, Joint.ANKLE, 0.045f, 50f, 89f) { pushPose(0.17f, 0.33f, it) }
private val pushBottom = M.solveTorso(pushA, Joint.ANKLE, 0.045f, 60f, 100f) { pushPose(0.10f, 0.17f, it) }

private val inclinePushA = Anchor(Joint.HAND, 0.24f, 0.30f)
private fun inclinePushPose(sx: Float, sy: Float, torso: Float) =
    M.shoulderAt(Pose(torso = torso, upperArm = 0f, forearm = 0f, thigh = -torso, shin = -torso, foot = 70f), inclinePushA, sx, sy)
private val inclinePushTop = M.solveTorso(inclinePushA, Joint.ANKLE, 0.045f, 20f, 85f) { inclinePushPose(0.21f, 0.62f, it) }
private val inclinePushBottom = M.solveTorso(inclinePushA, Joint.ANKLE, 0.045f, 30f, 89f) { inclinePushPose(0.15f, 0.45f, it) }

private val pikeA = Anchor(Joint.HAND, 0.16f, 0.012f)
private fun pikePose(sx: Float, sy: Float, torso: Float) =
    M.shoulderAt(Pose(torso = torso, upperArm = 0f, forearm = 0f, thigh = 100f - torso, shin = 100f - torso, foot = 50f), pikeA, sx, sy)
private val pikeTop = M.solveTorso(pikeA, Joint.ANKLE, 0.04f, 110f, 160f) { pikePose(0.10f, 0.30f, it) }
private val pikeBottom = M.solveTorso(pikeA, Joint.ANKLE, 0.04f, 110f, 170f) { pikePose(0.06f, 0.17f, it) }

private val dipA = Anchor(Joint.HAND, 0.06f, 0.56f)
private val dipTop = M.shoulderAt(Pose(torso = 5f, upperArm = 0f, forearm = 0f, thigh = 25f, shin = -70f, foot = 40f), dipA, 0.055f, 0.877f)
private val dipBottom = M.shoulderAt(Pose(torso = 22f, upperArm = 0f, forearm = 0f, thigh = 40f, shin = -55f, foot = 40f), dipA, 0.0f, 0.72f)

private val ohpA = Anchor(Joint.ANKLE, 0f, G)
private val ohpBase = Pose(torso = -3f, upperArm = 0f, forearm = 0f, thigh = 0f, shin = 0f)
private val ohpBottom = M.at(ohpBase, ohpA, Joint.SHOULDER).let { s -> M.arms(ohpBase, ohpA, s.x + 0.10f, s.y + 0.01f) }
private val ohpTop = M.at(ohpBase, ohpA, Joint.SHOULDER).let { s -> M.arms(ohpBase, ohpA, s.x + 0.015f, s.y + 0.317f) }

private val seatedPressA = Anchor(Joint.HIP, 0f, 0.30f)
private val seatedPressBase = M.legs(Pose(torso = -6f, upperArm = 0f, forearm = 0f, thigh = 90f, shin = 0f), seatedPressA, 0.25f, G)
private val seatedPressBottom = M.at(seatedPressBase, seatedPressA, Joint.SHOULDER).let { s -> M.arms(seatedPressBase, seatedPressA, s.x + 0.05f, s.y + 0.06f) }
private val seatedPressTop = M.at(seatedPressBase, seatedPressA, Joint.SHOULDER).let { s -> M.arms(seatedPressBase, seatedPressA, s.x + 0.01f, s.y + 0.318f) }

private val frontA = Anchor(Joint.HIP, 0f, 0.514f)

// ---- Pulling -------------------------------------------------------------------------------
private val pulldownA = Anchor(Joint.HIP, 0f, 0.30f)
private val pulldownBase = M.legs(Pose(torso = -12f, upperArm = 170f, forearm = 170f, thigh = 90f, shin = 0f), pulldownA, 0.26f, G)
private val pulldownTop = M.at(pulldownBase, pulldownA, Joint.SHOULDER).let { s -> M.arms(pulldownBase, pulldownA, s.x + 0.06f, s.y + 0.312f) }
private val pulldownBottom = M.at(pulldownBase, pulldownA, Joint.SHOULDER).let { s -> M.arms(pulldownBase, pulldownA, s.x + 0.07f, s.y + 0.01f) }

private val bandPdA = Anchor(Joint.KNEE, 0f, 0.04f)
private val bandPdBase = Pose(torso = -4f, upperArm = 0f, forearm = 0f, thigh = 0f, shin = -90f)
private val bandPdTop = M.at(bandPdBase, bandPdA, Joint.SHOULDER).let { s -> M.arms(bandPdBase, bandPdA, s.x + 0.05f, s.y + 0.314f) }
private val bandPdBottom = M.at(bandPdBase, bandPdA, Joint.SHOULDER).let { s -> M.arms(bandPdBase, bandPdA, s.x + 0.07f, s.y + 0.01f) }

private val pullupA = Anchor(Joint.HAND, 0.05f, 0.98f)
private val pullupHang = M.shoulderAt(Pose(torso = -6f, upperArm = 0f, forearm = 0f, thigh = 30f, shin = -75f, foot = 50f), pullupA, 0.035f, 0.662f)
private val pullupTop = M.shoulderAt(Pose(torso = -14f, upperArm = 0f, forearm = 0f, thigh = 35f, shin = -70f, foot = 50f), pullupA, -0.01f, 0.86f)

private val rowA = Anchor(Joint.HIP, 0f, 0.20f)
private val rowReach = M.legs(Pose(torso = 14f, upperArm = 85f, forearm = 85f, thigh = 100f, shin = 70f), rowA, 0.44f, 0.17f)
    .let { p -> M.at(p, rowA, Joint.SHOULDER).let { s -> M.arms(p, rowA, s.x + 0.31f, s.y - 0.06f) } }
private val rowPull = M.legs(Pose(torso = -6f, upperArm = 0f, forearm = 0f, thigh = 100f, shin = 70f), rowA, 0.44f, 0.17f)
    .let { p -> M.torsoPoint(p, rowA, 0.55f, 0.07f).let { t -> M.arms(p, rowA, t.x, t.y) } }

private val dbRowA = Anchor(Joint.ANKLE, 0.10f, G)
private val dbRowBase = M.farLeg(Pose(torso = 78f, upperArm = 0f, forearm = 0f, thigh = 22f, shin = -8f), dbRowA, -0.17f, G)
    .let { p -> M.farArm(p, dbRowA, 0.46f, 0.43f) }
private val dbRowDown = dbRowBase
private val dbRowUp = M.torsoPoint(dbRowBase, dbRowA, 0.25f, -0.02f).let { t -> M.nearArm(dbRowBase, dbRowA, t.x, t.y - 0.07f) }

private val bbRowA = Anchor(Joint.ANKLE, 0f, G)
private val bbRowBase = Pose(torso = 62f, upperArm = 0f, forearm = 0f, thigh = 34f, shin = -14f)
private val bbRowUp = M.torsoPoint(bbRowBase, bbRowA, 0.55f, 0.075f).let { t -> M.arms(bbRowBase, bbRowA, t.x, t.y) }

private val invRowA = Anchor(Joint.HAND, -0.18f, 0.50f)
private fun invRow(sx: Float, sy: Float, torso: Float) =
    M.shoulderAt(Pose(torso = torso, upperArm = 0f, forearm = 0f, thigh = -torso, shin = -torso, foot = -70f), invRowA, sx, sy)
private val invRowDown = M.solveTorso(invRowA, Joint.ANKLE, 0.04f, -89f, -55f) { invRow(-0.155f, 0.183f, it) }
private val invRowUp = M.solveTorso(invRowA, Joint.ANKLE, 0.04f, -89f, -45f) { invRow(-0.11f, 0.39f, it) }

private val sapA = Anchor(Joint.ANKLE, 0f, G)

internal val upperBodyExercises = listOf(
    // ---------------- Chest / pressing ----------------
    Exercise(
        id = "barbell_bench_press", name = "Barbell Bench Press", pattern = MovementPattern.HORIZONTAL_PUSH,
        primary = listOf(CHEST), secondary = listOf(FRONT_DELTS, TRICEPS),
        equipment = setOf(BARBELL, BENCH), loadType = LoadType.BARBELL, isCompound = true, difficulty = 2,
        stress = setOf(Limitation.SHOULDER, Limitation.WRIST),
        setup = listOf(
            "Lie on the bench with eyes under the bar, feet flat on the floor.",
            "Grip a little wider than shoulder-width. Pull your shoulder blades back and down.",
        ),
        steps = listOf(
            "Unrack and hold the bar over your shoulders with straight arms.",
            "Lower it to your lower chest, elbows about 45–70° from your body.",
            "Press up and slightly back to finish over your shoulders.",
        ),
        mistakes = listOf("Bouncing the bar off the chest", "Elbows flared straight out to 90°", "Feet floating or hips lifting off the bench"),
        breathing = "Inhale as the bar comes down, hold briefly at the chest, exhale as you press.",
        safety = listOf("Use safety arms or a spotter, and never use a thumbless grip.", "If training alone, set safeties just below chest height."),
        easierIds = listOf("db_bench_press", "machine_chest_press", "push_up"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.HIP, anchorX = benchA.x, anchorY = benchA.y,
            keyframes = listOf(benchTop, benchBottom),
            props = listOf(Prop.Bench(-0.44f, 0.10f, 0.255f), Prop.Barbell(at = Joint.HAND)),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Press", startsAtTop = true, outSec = 2.0f, backSec = 1.2f,
        ),
    ),
    Exercise(
        id = "db_bench_press", name = "Dumbbell Bench Press", pattern = MovementPattern.HORIZONTAL_PUSH,
        primary = listOf(CHEST), secondary = listOf(FRONT_DELTS, TRICEPS),
        equipment = setOf(DUMBBELLS, BENCH), loadType = LoadType.DUMBBELL, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.SHOULDER),
        setup = listOf("Sit with dumbbells on your thighs, then lie back and kick them up to your chest.", "Feet flat, shoulder blades pulled back."),
        steps = listOf("Press the dumbbells up until arms are straight over your shoulders.", "Lower them to the sides of your chest under control.", "Press back up."),
        mistakes = listOf("Dropping the dumbbells too low and losing shoulder position", "Clanging the dumbbells together", "Flaring elbows to 90°"),
        breathing = "Inhale on the way down, exhale as you press.",
        safety = listOf("To finish, bring the dumbbells to your chest and sit up with them on your thighs — don't drop them out to the sides."),
        easierIds = listOf("machine_chest_press", "push_up"), harderIds = listOf("barbell_bench_press"),
        motion = Motion(
            anchor = Joint.HIP, anchorX = benchA.x, anchorY = benchA.y,
            keyframes = listOf(benchTop, benchBottom),
            props = listOf(Prop.Bench(-0.44f, 0.10f, 0.255f), Prop.Dumbbell()),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Press", startsAtTop = true, outSec = 2.0f, backSec = 1.2f,
        ),
    ),
    Exercise(
        id = "incline_db_press", name = "Incline Dumbbell Press", pattern = MovementPattern.INCLINE_PUSH,
        primary = listOf(CHEST, FRONT_DELTS), secondary = listOf(TRICEPS),
        equipment = setOf(DUMBBELLS, BENCH), loadType = LoadType.DUMBBELL, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.SHOULDER),
        setup = listOf("Set the bench to about 30–45°.", "Kick the dumbbells up to shoulder level, palms facing forward or slightly in."),
        steps = listOf("Press up until your arms are straight above your upper chest.", "Lower slowly to the sides of your upper chest.", "Keep your shoulder blades pinned to the bench."),
        mistakes = listOf("Bench set too steep (turns into a shoulder press)", "Arching off the bench", "Short range at the bottom"),
        breathing = "Inhale as you lower, exhale as you press.",
        safety = listOf("Lower the dumbbells to your thighs and sit up to finish."),
        easierIds = listOf("incline_push_up", "machine_chest_press"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.HIP, anchorX = inclineA.x, anchorY = inclineA.y,
            keyframes = listOf(inclineBase, inclineBottom),
            props = listOf(Prop.Bench(-0.10f, 0.15f, 0.27f, backrestDeg = 55f, backX = -0.06f, backLength = 0.44f), Prop.Dumbbell()),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Press", startsAtTop = true, outSec = 2.0f, backSec = 1.2f,
        ),
    ),
    Exercise(
        id = "machine_chest_press", name = "Machine Chest Press", pattern = MovementPattern.HORIZONTAL_PUSH,
        primary = listOf(CHEST), secondary = listOf(FRONT_DELTS, TRICEPS),
        equipment = setOf(CHEST_PRESS_MACHINE), loadType = LoadType.MACHINE, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.SHOULDER),
        setup = listOf("Adjust the seat so the handles line up with your mid-chest.", "Back flat against the pad, feet on the floor."),
        steps = listOf("Press the handles forward until your arms are nearly straight.", "Return slowly until you feel a stretch across the chest.", "Keep shoulders down and back throughout."),
        mistakes = listOf("Seat too low so handles are at the shoulders", "Shoulders rolling forward at the end", "Letting the stack crash"),
        breathing = "Exhale as you press, inhale on the way back.",
        safety = listOf("Don't let the handles pull your shoulders past a comfortable stretch."),
        easierIds = listOf("push_up"), harderIds = listOf("db_bench_press"),
        motion = Motion(
            anchor = Joint.HIP, anchorX = chestPressA.x, anchorY = chestPressA.y,
            keyframes = listOf(chestPressIn, chestPressOut),
            props = listOf(Prop.Bench(-0.12f, 0.16f, 0.27f, backrestDeg = 10f, backX = -0.1f, backLength = 0.5f)),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE), phaseOut = "Press", phaseBack = "Return",
        ),
    ),
    Exercise(
        id = "push_up", name = "Push-up", pattern = MovementPattern.HORIZONTAL_PUSH,
        primary = listOf(CHEST), secondary = listOf(FRONT_DELTS, TRICEPS, ABS),
        equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.WRIST, Limitation.SHOULDER),
        setup = listOf("Hands slightly wider than shoulders, fingers spread.", "Body in a straight line from head to heels, glutes and abs tight."),
        steps = listOf("Lower your chest toward the floor, elbows about 45° from your body.", "Stop just above the floor.", "Push the floor away until arms are straight."),
        mistakes = listOf("Hips sagging", "Head poking forward", "Only moving halfway"),
        breathing = "Inhale down, exhale up.",
        safety = listOf("Do them on a bench or wall (incline push-up) until you can do 8 good reps."),
        easierIds = listOf("incline_push_up"), harderIds = listOf("dips", "db_bench_press"),
        motion = Motion(
            anchor = Joint.HAND, anchorX = pushA.x, anchorY = pushA.y,
            keyframes = listOf(pushTop, pushBottom),
            trace = Joint.SHOULDER, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Push", startsAtTop = true, outSec = 1.6f, backSec = 1.0f,
        ),
    ),
    Exercise(
        id = "incline_push_up", name = "Incline Push-up", pattern = MovementPattern.HORIZONTAL_PUSH,
        primary = listOf(CHEST), secondary = listOf(FRONT_DELTS, TRICEPS),
        equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.WRIST),
        setup = listOf("Hands on a sturdy bench, table edge or kitchen counter.", "Walk your feet back until your body is straight."),
        steps = listOf("Lower your chest to the edge.", "Keep elbows angled back about 45°.", "Push back to straight arms."),
        mistakes = listOf("Hips piking up", "Surface that can slide", "Partial reps"),
        breathing = "Inhale down, exhale up.",
        safety = listOf("Make sure the surface can't slip or tip."),
        easierIds = emptyList(), harderIds = listOf("push_up"),
        motion = Motion(
            anchor = Joint.HAND, anchorX = inclinePushA.x, anchorY = inclinePushA.y,
            keyframes = listOf(inclinePushTop, inclinePushBottom),
            props = listOf(Prop.Box(0.14f, 0.40f, 0.29f)),
            trace = Joint.SHOULDER, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Push", startsAtTop = true, outSec = 1.6f, backSec = 1.0f,
        ),
    ),
    Exercise(
        id = "dips", name = "Parallel Bar Dip", pattern = MovementPattern.HORIZONTAL_PUSH,
        primary = listOf(CHEST, TRICEPS), secondary = listOf(FRONT_DELTS),
        equipment = setOf(DIP_BARS), loadType = LoadType.BODYWEIGHT, isCompound = true, difficulty = 3,
        stress = setOf(Limitation.SHOULDER, Limitation.ELBOW),
        setup = listOf("Support yourself on straight arms between the bars.", "Bend your knees and cross your ankles behind you."),
        steps = listOf("Lean slightly forward and lower until your upper arms are about parallel to the floor.", "Keep your shoulders down, away from your ears.", "Press back up to straight arms."),
        mistakes = listOf("Dropping too deep and shrugging the shoulders up", "Swinging the legs", "Elbows flaring wide"),
        breathing = "Inhale on the way down, exhale as you press.",
        safety = listOf("Skip or shorten the range if the front of your shoulder feels pinchy.", "Use an assisted dip machine or band to learn."),
        easierIds = listOf("push_up"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.HAND, anchorX = dipA.x, anchorY = dipA.y,
            keyframes = listOf(dipTop, dipBottom),
            props = listOf(Prop.FixedBar(dipA.x, dipA.y - 0.02f)),
            trace = Joint.SHOULDER, phaseOut = "Lower", phaseBack = "Press", startsAtTop = true, outSec = 1.8f, backSec = 1.1f,
        ),
    ),
    // ---------------- Shoulders ----------------
    Exercise(
        id = "overhead_press", name = "Standing Overhead Press", pattern = MovementPattern.VERTICAL_PUSH,
        primary = listOf(FRONT_DELTS), secondary = listOf(SIDE_DELTS, TRICEPS, ABS),
        equipment = setOf(BARBELL, SQUAT_RACK), loadType = LoadType.BARBELL, isCompound = true, difficulty = 2,
        stress = setOf(Limitation.SHOULDER, Limitation.LOWER_BACK),
        setup = listOf("Unrack the bar at collarbone height, hands just outside shoulders, elbows slightly in front of the bar.", "Feet hip-width, glutes and abs braced."),
        steps = listOf("Press the bar straight up, moving your head back slightly to clear it.", "Once past your forehead, push your head 'through' so the bar finishes over mid-foot.", "Lower to the collarbones under control."),
        mistakes = listOf("Leaning back and turning it into a standing incline press", "Pressing the bar forward around the face", "Flared ribs"),
        breathing = "Brace before each rep; exhale near the top.",
        safety = listOf("Squeeze glutes to protect your lower back."),
        easierIds = listOf("seated_db_shoulder_press"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = ohpA.x, anchorY = ohpA.y,
            keyframes = listOf(ohpBottom, ohpTop),
            props = listOf(Prop.Barbell(at = Joint.HAND)),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE), phaseOut = "Press", phaseBack = "Lower",
        ),
    ),
    Exercise(
        id = "seated_db_shoulder_press", name = "Seated Dumbbell Shoulder Press", pattern = MovementPattern.VERTICAL_PUSH,
        primary = listOf(FRONT_DELTS), secondary = listOf(SIDE_DELTS, TRICEPS),
        equipment = setOf(DUMBBELLS, BENCH), loadType = LoadType.DUMBBELL, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.SHOULDER),
        setup = listOf("Set the bench upright (about 80–90°).", "Dumbbells at shoulder height, palms forward or slightly in."),
        steps = listOf("Press the dumbbells overhead until your arms are straight.", "Lower until they're around ear level.", "Keep your back against the pad."),
        mistakes = listOf("Arching away from the backrest", "Lowering only a few centimetres", "Letting elbows drift behind your body"),
        breathing = "Exhale as you press, inhale as you lower.",
        safety = listOf("Use a neutral grip if overhead pressing bothers your shoulders."),
        easierIds = listOf("pike_push_up"), harderIds = listOf("overhead_press"),
        motion = Motion(
            anchor = Joint.HIP, anchorX = seatedPressA.x, anchorY = seatedPressA.y,
            keyframes = listOf(seatedPressBottom, seatedPressTop),
            props = listOf(Prop.Bench(-0.12f, 0.15f, 0.27f, backrestDeg = 6f, backX = -0.09f, backLength = 0.55f), Prop.Dumbbell()),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE), phaseOut = "Press", phaseBack = "Lower",
        ),
    ),
    Exercise(
        id = "pike_push_up", name = "Pike Push-up", pattern = MovementPattern.VERTICAL_PUSH,
        primary = listOf(FRONT_DELTS), secondary = listOf(TRICEPS, SIDE_DELTS),
        equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT, isCompound = true, difficulty = 2,
        stress = setOf(Limitation.SHOULDER, Limitation.WRIST),
        setup = listOf("Start in a push-up position, then walk your feet in and lift your hips into an upside-down V.", "Hands shoulder-width."),
        steps = listOf("Bend your elbows to lower the top of your head toward the floor in front of your hands.", "Keep hips high.", "Press back up."),
        mistakes = listOf("Hips dropping so it becomes a push-up", "Elbows flaring wide", "Rushing"),
        breathing = "Inhale down, exhale up.",
        safety = listOf("Lower slowly — your head goes toward the floor. Use a cushion while learning."),
        easierIds = listOf("push_up"), harderIds = listOf("seated_db_shoulder_press"),
        motion = Motion(
            anchor = Joint.HAND, anchorX = pikeA.x, anchorY = pikeA.y,
            keyframes = listOf(pikeTop, pikeBottom),
            trace = Joint.HEAD, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Press", startsAtTop = true, outSec = 1.8f, backSec = 1.1f,
        ),
    ),
    Exercise(
        id = "lateral_raise", name = "Dumbbell Lateral Raise", pattern = MovementPattern.LATERAL_RAISE,
        primary = listOf(SIDE_DELTS), secondary = listOf(TRAPS),
        equipment = setOf(DUMBBELLS), loadType = LoadType.DUMBBELL, isCompound = false, difficulty = 1,
        setup = listOf("Stand tall with light dumbbells at your sides, elbows softly bent.", "Lean very slightly forward."),
        steps = listOf("Raise the dumbbells out to the sides, leading with the elbows.", "Stop around shoulder height.", "Lower slowly — take about twice as long down as up."),
        mistakes = listOf("Swinging with the body", "Shrugging the shoulders up", "Going too heavy and cutting the range"),
        breathing = "Exhale as you raise, inhale as you lower.",
        safety = listOf("Light weights are normal here — 2–8 kg is plenty for most people."),
        easierIds = emptyList(), harderIds = listOf("cable_lateral_raise"),
        motion = Motion(
            view = FigureView.FRONT, anchor = Joint.HIP, anchorX = frontA.x, anchorY = frontA.y,
            keyframes = listOf(
                Pose(torso = 0f, upperArm = 8f, forearm = 14f, thigh = 4f, shin = 4f),
                Pose(torso = 0f, upperArm = 86f, forearm = 94f, thigh = 4f, shin = 4f),
            ),
            props = listOf(Prop.Dumbbell()), trace = Joint.HAND, phaseOut = "Raise", phaseBack = "Lower",
        ),
    ),
    Exercise(
        id = "cable_lateral_raise", name = "Cable Lateral Raise", pattern = MovementPattern.LATERAL_RAISE,
        primary = listOf(SIDE_DELTS), equipment = setOf(CABLE), loadType = LoadType.CABLE,
        isCompound = false, difficulty = 1, unilateral = true,
        setup = listOf("Set a single handle at the lowest position.", "Stand side-on, holding the handle with the hand farther from the stack."),
        steps = listOf("Raise your arm out to the side to shoulder height.", "Lower slowly until the hand crosses in front of your hip.", "Finish the set, then switch sides."),
        mistakes = listOf("Leaning away to cheat the weight up", "Shrugging", "Bending the elbow more as you lift"),
        breathing = "Exhale up, inhale down.",
        safety = listOf("Hold the machine with your free hand for stability."),
        easierIds = listOf("lateral_raise"), harderIds = emptyList(),
        motion = Motion(
            view = FigureView.FRONT, anchor = Joint.HIP, anchorX = frontA.x, anchorY = frontA.y,
            keyframes = listOf(
                Pose(torso = 0f, upperArm = -12f, forearm = -18f, thigh = 4f, shin = 4f, upperArmFar = 8f, forearmFar = 8f),
                Pose(torso = 0f, upperArm = 86f, forearm = 90f, thigh = 4f, shin = 4f, upperArmFar = 8f, forearmFar = 8f),
            ),
            props = listOf(Prop.Cable(pulleyX = -0.2f, pulleyY = 0.06f)), trace = Joint.HAND,
            phaseOut = "Raise", phaseBack = "Lower",
        ),
    ),
    Exercise(
        id = "cable_crossover", name = "Cable Crossover", pattern = MovementPattern.CHEST_FLY,
        primary = listOf(CHEST), secondary = listOf(FRONT_DELTS),
        equipment = setOf(CABLE), loadType = LoadType.CABLE, isCompound = false, difficulty = 1,
        stress = setOf(Limitation.SHOULDER),
        setup = listOf("Set both pulleys at the top. Grab a handle in each hand and step forward into a split stance.", "Soft bend in the elbows; keep it fixed."),
        steps = listOf("Bring your hands down and together in front of your lower chest in a wide arc.", "Squeeze the chest for a moment.", "Return slowly until you feel a comfortable stretch."),
        mistakes = listOf("Bending and straightening the elbows (turns into a press)", "Letting the cables yank the arms back", "Rounding the shoulders forward"),
        breathing = "Exhale as the hands come together, inhale as they open.",
        safety = listOf("Stretch only as far as feels comfortable at the front of the shoulder."),
        easierIds = listOf("machine_chest_press"), harderIds = emptyList(),
        motion = Motion(
            view = FigureView.FRONT, anchor = Joint.HIP, anchorX = frontA.x, anchorY = frontA.y,
            keyframes = listOf(
                Pose(torso = 0f, upperArm = 112f, forearm = 122f, thigh = 6f, shin = 6f),
                Pose(torso = 0f, upperArm = 22f, forearm = -52f, thigh = 6f, shin = 6f),
            ),
            props = listOf(Prop.Cable(0.46f, 0.98f, Joint.HAND), Prop.Cable(-0.46f, 0.98f, Joint.HAND_FAR)),
            trace = Joint.HAND, phaseOut = "Squeeze", phaseBack = "Open",
        ),
    ),
    // ---------------- Back / pulling ----------------
    Exercise(
        id = "lat_pulldown", name = "Lat Pulldown", pattern = MovementPattern.VERTICAL_PULL,
        primary = listOf(LATS), secondary = listOf(UPPER_BACK, BICEPS, REAR_DELTS),
        equipment = setOf(LAT_PULLDOWN), loadType = LoadType.CABLE, isCompound = true, difficulty = 1,
        setup = listOf("Adjust the thigh pad so it holds you down firmly.", "Grip the bar a little wider than shoulder-width."),
        steps = listOf("Pull the bar down to your upper chest, driving your elbows down toward your back pockets.", "Lean back only slightly.", "Let the bar rise until your arms are straight and you feel the lats stretch."),
        mistakes = listOf("Leaning far back and rowing the weight", "Pulling the bar behind the neck", "Only pulling halfway"),
        breathing = "Exhale as you pull down, inhale as the bar goes up.",
        safety = listOf("Control the bar on the way up — don't let it yank your shoulders."),
        easierIds = emptyList(), harderIds = listOf("pull_up"),
        motion = Motion(
            anchor = Joint.HIP, anchorX = pulldownA.x, anchorY = pulldownA.y,
            keyframes = listOf(pulldownTop, pulldownBottom),
            props = listOf(
                Prop.Bench(-0.14f, 0.15f, 0.27f), Prop.Cable(0.10f, 1.10f), Prop.Pad(at = Joint.KNEE, dx = -0.02f, dy = 0.05f, radius = 0.03f),
            ),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE), phaseOut = "Pull", phaseBack = "Release",
        ),
    ),
    Exercise(
        id = "band_lat_pulldown", name = "Kneeling Band Pulldown", pattern = MovementPattern.VERTICAL_PULL,
        primary = listOf(LATS), secondary = listOf(UPPER_BACK, BICEPS),
        equipment = setOf(BANDS), loadType = LoadType.BAND, isCompound = true, difficulty = 1,
        setup = listOf("Anchor a band high (over a door with a door anchor, or a pull-up bar).", "Kneel facing it, holding an end in each hand with arms overhead."),
        steps = listOf("Pull your elbows down to your sides, bringing your hands to shoulder level.", "Squeeze your lats and shoulder blades down.", "Let your arms rise slowly back overhead."),
        mistakes = listOf("Leaning back to stretch the band", "Shrugging", "Letting the band snap your arms up"),
        breathing = "Exhale as you pull, inhale as you return.",
        safety = listOf("Make sure the anchor is secure and the band is undamaged."),
        easierIds = emptyList(), harderIds = listOf("lat_pulldown", "pull_up"),
        motion = Motion(
            anchor = Joint.KNEE, anchorX = bandPdA.x, anchorY = bandPdA.y,
            keyframes = listOf(bandPdTop, bandPdBottom),
            props = listOf(Prop.Band(0.08f, 1.08f)),
            trace = Joint.HAND, phaseOut = "Pull", phaseBack = "Return",
        ),
    ),
    Exercise(
        id = "pull_up", name = "Pull-up", pattern = MovementPattern.VERTICAL_PULL,
        primary = listOf(LATS), secondary = listOf(UPPER_BACK, BICEPS, FOREARMS),
        equipment = setOf(PULL_UP_BAR), loadType = LoadType.BODYWEIGHT, isCompound = true, difficulty = 3,
        stress = setOf(Limitation.SHOULDER, Limitation.ELBOW),
        setup = listOf("Hang from the bar with an overhand grip slightly wider than shoulders.", "Brace your abs and squeeze your glutes so you don't swing."),
        steps = listOf("Pull your elbows down and back until your chin clears the bar.", "Lower all the way to a full hang under control.", "Start each rep from a still position."),
        mistakes = listOf("Kipping or swinging", "Half reps from a bent-arm start", "Craning the neck to get the chin over"),
        breathing = "Exhale as you pull up, inhale on the way down.",
        safety = listOf("Use a band or assisted machine, or do slow negatives, until you can do 3–5 clean reps."),
        easierIds = listOf("lat_pulldown", "inverted_row"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.HAND, anchorX = pullupA.x, anchorY = pullupA.y,
            keyframes = listOf(pullupHang, pullupTop),
            props = listOf(Prop.FixedBar(pullupA.x, pullupA.y)),
            trace = Joint.SHOULDER, phaseOut = "Pull", phaseBack = "Lower",
        ),
    ),
    Exercise(
        id = "seated_cable_row", name = "Seated Cable Row", pattern = MovementPattern.HORIZONTAL_PULL,
        primary = listOf(UPPER_BACK, LATS), secondary = listOf(REAR_DELTS, BICEPS),
        equipment = setOf(ROW_MACHINE), loadType = LoadType.CABLE, isCompound = true, difficulty = 1,
        setup = listOf("Sit with feet on the platform, knees slightly bent.", "Grab the handle and sit tall with arms extended."),
        steps = listOf("Pull the handle to your lower ribs, driving the elbows back.", "Squeeze your shoulder blades together briefly.", "Let your arms extend forward and your shoulders reach to stretch the upper back."),
        mistakes = listOf("Rocking the torso back and forth", "Shrugging the shoulders up to the ears", "Rounding the lower back"),
        breathing = "Exhale as you pull, inhale as you reach forward.",
        safety = listOf("Keep a neutral spine — the movement comes from the arms and shoulder blades."),
        easierIds = listOf("band_row"), harderIds = listOf("barbell_row"),
        motion = Motion(
            anchor = Joint.HIP, anchorX = rowA.x, anchorY = rowA.y,
            keyframes = listOf(rowReach, rowPull),
            props = listOf(Prop.Box(-0.16f, 0.14f, 0.17f), Prop.Cable(0.6f, 0.21f), Prop.Box(0.47f, 0.52f, 0.25f)),
            trace = Joint.HAND, phaseOut = "Pull", phaseBack = "Reach",
        ),
    ),
    Exercise(
        id = "band_row", name = "Seated Band Row", pattern = MovementPattern.HORIZONTAL_PULL,
        primary = listOf(UPPER_BACK, LATS), secondary = listOf(REAR_DELTS, BICEPS),
        equipment = setOf(BANDS), loadType = LoadType.BAND, isCompound = true, difficulty = 1,
        setup = listOf("Sit on the floor with legs out, loop the band around your feet.", "Hold an end in each hand, arms extended, back tall."),
        steps = listOf("Row your hands to your lower ribs, elbows close to your sides.", "Squeeze your shoulder blades together.", "Return slowly."),
        mistakes = listOf("Leaning back to stretch the band", "Rounded back", "Letting the band snap back"),
        breathing = "Exhale as you pull, inhale as you return.",
        safety = listOf("Check the band for nicks or tears before use."),
        easierIds = emptyList(), harderIds = listOf("seated_cable_row", "one_arm_db_row"),
        motion = Motion(
            anchor = Joint.HIP, anchorX = rowA.x, anchorY = rowA.y,
            keyframes = listOf(rowReach, rowPull),
            props = listOf(Prop.Box(-0.16f, 0.14f, 0.17f), Prop.Band(0.47f, 0.17f)),
            trace = Joint.HAND, phaseOut = "Pull", phaseBack = "Return",
        ),
    ),
    Exercise(
        id = "one_arm_db_row", name = "One-Arm Dumbbell Row", pattern = MovementPattern.HORIZONTAL_PULL,
        primary = listOf(LATS, UPPER_BACK), secondary = listOf(REAR_DELTS, BICEPS),
        equipment = setOf(DUMBBELLS, BENCH), loadType = LoadType.DUMBBELL, isCompound = true, difficulty = 1, unilateral = true,
        setup = listOf("Place your free hand on a bench, feet staggered, back flat and roughly parallel to the floor.", "Hold the dumbbell with a straight arm under your shoulder."),
        steps = listOf("Pull the dumbbell toward your hip, keeping the elbow close.", "Pause at the top without twisting your torso.", "Lower until your arm is straight and the shoulder stretches down."),
        mistakes = listOf("Twisting the torso to lift the weight", "Pulling to the chest instead of the hip", "Jerking the weight"),
        breathing = "Exhale as you row, inhale as you lower.",
        safety = listOf("Keep your back flat; brace with the supporting arm."),
        easierIds = listOf("band_row"), harderIds = listOf("barbell_row"),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = dbRowA.x, anchorY = dbRowA.y,
            keyframes = listOf(dbRowDown, dbRowUp),
            props = listOf(Prop.Box(0.36f, 0.62f, 0.40f), Prop.Dumbbell(alsoFar = false)),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE, Joint.ANKLE_FAR), phaseOut = "Row", phaseBack = "Lower",
        ),
    ),
    Exercise(
        id = "barbell_row", name = "Bent-Over Barbell Row", pattern = MovementPattern.HORIZONTAL_PULL,
        primary = listOf(UPPER_BACK, LATS), secondary = listOf(REAR_DELTS, BICEPS, LOWER_BACK),
        equipment = setOf(BARBELL), loadType = LoadType.BARBELL, isCompound = true, difficulty = 2,
        stress = setOf(Limitation.LOWER_BACK),
        setup = listOf("Hold the bar with an overhand grip just outside your knees.", "Hinge forward to about 45–60°, knees bent, back flat."),
        steps = listOf("Row the bar to your lower ribs.", "Squeeze your shoulder blades together.", "Lower to straight arms without changing your torso angle."),
        mistakes = listOf("Standing up as you row", "Rounding the lower back", "Using momentum from the hips"),
        breathing = "Brace before each rep; exhale as the bar touches.",
        safety = listOf("If your lower back fatigues first, switch to a chest-supported or cable row."),
        easierIds = listOf("one_arm_db_row", "seated_cable_row"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = bbRowA.x, anchorY = bbRowA.y,
            keyframes = listOf(bbRowBase, bbRowUp),
            props = listOf(Prop.Barbell(at = Joint.HAND)),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE), phaseOut = "Row", phaseBack = "Lower",
        ),
    ),
    Exercise(
        id = "inverted_row", name = "Inverted Row", pattern = MovementPattern.HORIZONTAL_PULL,
        primary = listOf(UPPER_BACK, LATS), secondary = listOf(REAR_DELTS, BICEPS, ABS),
        equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT, isCompound = true, difficulty = 2,
        setup = listOf("Lie under a sturdy waist-height bar or the edge of a solid table.", "Grip it, straighten your body, heels on the floor."),
        steps = listOf("Pull your chest to the bar, keeping your body straight.", "Pause, then lower to straight arms.", "Bend your knees to make it easier."),
        mistakes = listOf("Hips sagging", "Shrugging", "Using an unstable surface"),
        breathing = "Exhale as you pull, inhale as you lower.",
        safety = listOf("Test that the bar or table can take your full weight before starting."),
        easierIds = listOf("band_row"), harderIds = listOf("pull_up"),
        motion = Motion(
            anchor = Joint.HAND, anchorX = invRowA.x, anchorY = invRowA.y,
            keyframes = listOf(invRowDown, invRowUp),
            props = listOf(Prop.FixedBar(invRowA.x, invRowA.y)),
            trace = Joint.SHOULDER, floorContacts = setOf(Joint.ANKLE), phaseOut = "Pull", phaseBack = "Lower",
        ),
    ),
    Exercise(
        id = "straight_arm_pulldown", name = "Straight-Arm Pulldown", pattern = MovementPattern.VERTICAL_PULL,
        primary = listOf(LATS), secondary = listOf(TRICEPS, ABS),
        equipment = setOf(CABLE), loadType = LoadType.CABLE, isCompound = false, difficulty = 1,
        setup = listOf("Set a bar or rope at the top of the cable.", "Step back, hinge slightly at the hips, arms straight up and forward."),
        steps = listOf("Sweep the bar down in an arc to your thighs, keeping arms straight.", "Squeeze the lats at the bottom.", "Return slowly to the stretch."),
        mistakes = listOf("Bending the elbows (turns into a pushdown)", "Moving the torso", "Shrugging"),
        breathing = "Exhale as you pull down, inhale as you return.",
        safety = listOf("Keep a soft, fixed bend in the elbows."),
        easierIds = emptyList(), harderIds = listOf("lat_pulldown"),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = sapA.x, anchorY = sapA.y,
            keyframes = listOf(
                Pose(torso = 25f, upperArm = 148f, forearm = 152f, thigh = 12f, shin = -8f),
                Pose(torso = 25f, upperArm = -8f, forearm = -4f, thigh = 12f, shin = -8f),
            ),
            props = listOf(Prop.Cable(0.45f, 1.02f)),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE), phaseOut = "Pull", phaseBack = "Return",
        ),
    ),
    Exercise(
        id = "cable_reverse_fly", name = "Cable Reverse Fly", pattern = MovementPattern.REAR_DELT,
        primary = listOf(REAR_DELTS), secondary = listOf(UPPER_BACK, TRAPS),
        equipment = setOf(CABLE), loadType = LoadType.CABLE, isCompound = false, difficulty = 1,
        setup = listOf("Set both pulleys at shoulder height. Cross the cables: left hand holds the right cable and vice versa.", "Stand centred, arms forward."),
        steps = listOf("Open your arms out to the sides in a wide arc until they line up with your body.", "Keep a soft elbow and lead with the back of the hands.", "Return slowly."),
        mistakes = listOf("Shrugging", "Bending elbows to row", "Arching the back"),
        breathing = "Exhale as you open, inhale as you return.",
        safety = listOf("Use light loads; the rear delts are small muscles."),
        easierIds = listOf("band_pull_apart"), harderIds = emptyList(),
        motion = Motion(
            view = FigureView.FRONT, anchor = Joint.HIP, anchorX = frontA.x, anchorY = frontA.y,
            keyframes = listOf(
                Pose(torso = 0f, upperArm = 70f, forearm = -76f, thigh = 6f, shin = 6f),
                Pose(torso = 0f, upperArm = 88f, forearm = 90f, thigh = 6f, shin = 6f),
            ),
            props = listOf(Prop.Cable(-0.46f, 0.78f, Joint.HAND), Prop.Cable(0.46f, 0.78f, Joint.HAND_FAR)),
            trace = Joint.HAND, phaseOut = "Open", phaseBack = "Return",
        ),
    ),
    Exercise(
        id = "band_pull_apart", name = "Band Pull-Apart", pattern = MovementPattern.REAR_DELT,
        primary = listOf(REAR_DELTS), secondary = listOf(UPPER_BACK, TRAPS),
        equipment = setOf(BANDS), loadType = LoadType.BAND, isCompound = false, difficulty = 1,
        setup = listOf("Hold a light band at shoulder height with straight arms, hands shoulder-width."),
        steps = listOf("Pull the band apart until it touches your chest, arms out to the sides.", "Squeeze your shoulder blades.", "Return slowly."),
        mistakes = listOf("Shrugging", "Bending the elbows", "Leaning back"),
        breathing = "Exhale as you pull apart, inhale as you return.",
        safety = listOf("Check the band for damage."),
        easierIds = emptyList(), harderIds = listOf("cable_reverse_fly"),
        motion = Motion(
            view = FigureView.FRONT, anchor = Joint.HIP, anchorX = frontA.x, anchorY = frontA.y,
            keyframes = listOf(
                Pose(torso = 0f, upperArm = 70f, forearm = -76f, thigh = 6f, shin = 6f),
                Pose(torso = 0f, upperArm = 88f, forearm = 90f, thigh = 6f, shin = 6f),
            ),
            props = listOf(Prop.Link(Joint.HAND, Joint.HAND_FAR)),
            trace = Joint.HAND, phaseOut = "Pull apart", phaseBack = "Return",
        ),
    ),
)
