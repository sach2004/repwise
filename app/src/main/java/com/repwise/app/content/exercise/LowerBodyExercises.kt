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

private const val GROUND = Body.ANKLE_HEIGHT

// Anchors and solved keyframes for motions with more than one contact point.
private val bssAnchor = Anchor(Joint.ANKLE, 0.12f, GROUND)
private val bssTop = M.farLeg(Pose(torso = 8f, upperArm = 0f, forearm = 0f, thigh = 22f, shin = -4f, footFar = 110f), bssAnchor, -0.36f, 0.29f)
private val bssBottom = M.farLeg(Pose(torso = 14f, upperArm = 0f, forearm = 0f, thigh = 86f, shin = -22f, footFar = 110f), bssAnchor, -0.36f, 0.29f)

private val splitAnchor = Anchor(Joint.ANKLE, 0.18f, GROUND)
private val splitTop = M.farLeg(Pose(torso = 4f, upperArm = 0f, forearm = 0f, thigh = 30f, shin = -6f, footFar = 55f), splitAnchor, -0.19f, 0.10f)
private val splitBottom = M.farLeg(Pose(torso = 6f, upperArm = 0f, forearm = 0f, thigh = 85f, shin = -12f, footFar = 55f), splitAnchor, -0.19f, 0.10f)

private val bridgeAnchor = Anchor(Joint.SHOULDER, -0.30f, 0.055f)
private val bridgeDown = M.legs(Pose(torso = -90f, upperArm = 88f, forearm = 88f, thigh = 120f, shin = -20f), bridgeAnchor, 0.20f, GROUND)
private val bridgeUp = M.legs(Pose(torso = -116f, upperArm = 92f, forearm = 92f, thigh = 100f, shin = -10f), bridgeAnchor, 0.20f, GROUND)

private val thrustAnchor = Anchor(Joint.SHOULDER, -0.31f, 0.27f)
private val thrustDown = M.legs(Pose(torso = -62f, upperArm = 0f, forearm = 0f, thigh = 115f, shin = -5f), thrustAnchor, 0.18f, GROUND)
    .let { M.arms(it, thrustAnchor, M.at(it, thrustAnchor, Joint.HIP).x + 0.01f, M.at(it, thrustAnchor, Joint.HIP).y + 0.06f) }
private val thrustUp = M.legs(Pose(torso = -92f, upperArm = 0f, forearm = 0f, thigh = 90f, shin = 0f), thrustAnchor, 0.18f, GROUND)
    .let { M.arms(it, thrustAnchor, M.at(it, thrustAnchor, Joint.HIP).x + 0.01f, M.at(it, thrustAnchor, Joint.HIP).y + 0.06f) }

private val hackAnchor = Anchor(Joint.ANKLE, 0.16f, 0.075f)
private val hackTop = Pose(torso = -18f, upperArm = 10f, forearm = 150f, thigh = 18f, shin = 18f, foot = -10f)
private val hackBottom = Pose(torso = -18f, upperArm = 10f, forearm = 150f, thigh = 118f, shin = -14f, foot = -10f)

private val pressAnchor = Anchor(Joint.HIP, -0.12f, 0.30f)
private val pressIn = Pose(torso = -50f, upperArm = 30f, forearm = 70f, thigh = 160f, shin = 72f, foot = -128f)
private val pressOut = Pose(torso = -50f, upperArm = 30f, forearm = 70f, thigh = 127f, shin = 125f, foot = -142f)

internal val lowerBodyExercises = listOf(
    Exercise(
        id = "barbell_back_squat", name = "Barbell Back Squat", pattern = MovementPattern.SQUAT,
        primary = listOf(QUADS, GLUTES), secondary = listOf(ADDUCTORS, LOWER_BACK),
        equipment = setOf(BARBELL, SQUAT_RACK), loadType = LoadType.BARBELL, isCompound = true, difficulty = 3,
        stress = setOf(Limitation.KNEE, Limitation.LOWER_BACK, Limitation.HIP),
        setup = listOf(
            "Set the bar in the rack at mid-chest height and the safety pins just below your bottom position.",
            "Step under the bar so it rests across your upper back (not your neck), hands just outside shoulders.",
            "Unrack, take two short steps back, feet about shoulder-width, toes turned out slightly.",
        ),
        steps = listOf(
            "Brace your trunk, then sit down and slightly back, letting knees travel forward over your toes.",
            "Descend under control until your thighs are around parallel or as deep as you can keep a neutral back.",
            "Drive up through the whole foot, keeping chest and hips rising together.",
        ),
        mistakes = listOf("Knees caving inward", "Heels lifting off the floor", "Hips shooting up first so the bar tips forward"),
        breathing = "Big breath and brace before each rep; hold it on the way down and breathe out near the top.",
        safety = listOf("Always use safety pins or spotter arms.", "Stop the set if your lower back rounds at the bottom."),
        easierIds = listOf("goblet_squat", "smith_squat", "leg_press"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = 0f, anchorY = GROUND,
            keyframes = listOf(
                Pose(torso = 6f, upperArm = -39f, forearm = 126f, thigh = 0f, shin = 0f),
                Pose(torso = 38f, upperArm = -7f, forearm = 158f, thigh = 95f, shin = -38f),
            ),
            props = listOf(Prop.Barbell(at = Joint.SHOULDER, dx = -0.03f, dy = 0.01f)),
            trace = Joint.HIP, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Stand up", startsAtTop = true,
            outSec = 2.0f, backSec = 1.3f,
        ),
    ),
    Exercise(
        id = "goblet_squat", name = "Goblet Squat", pattern = MovementPattern.SQUAT,
        primary = listOf(QUADS, GLUTES), secondary = listOf(ADDUCTORS, ABS),
        equipment = setOf(DUMBBELLS), loadType = LoadType.DUMBBELL, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.KNEE),
        setup = listOf(
            "Hold one dumbbell vertically against your chest, cupping the top end with both hands.",
            "Stand with feet shoulder-width or slightly wider, toes turned out a little.",
        ),
        steps = listOf(
            "Sit straight down between your heels, keeping the dumbbell close to your chest.",
            "Let your elbows track inside your knees at the bottom.",
            "Push the floor away and stand tall.",
        ),
        mistakes = listOf("Letting the dumbbell drift away from the chest", "Rounding the upper back", "Rising onto the toes"),
        breathing = "Inhale and brace at the top, exhale as you pass the hardest part on the way up.",
        safety = listOf("If ankles are stiff, place small plates under your heels instead of leaning forward."),
        easierIds = listOf("bodyweight_squat"), harderIds = listOf("barbell_back_squat", "bulgarian_split_squat"),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = 0f, anchorY = GROUND,
            keyframes = listOf(
                Pose(torso = 4f, upperArm = 19f, forearm = 164f, thigh = 0f, shin = 0f),
                Pose(torso = 25f, upperArm = 40f, forearm = 185f, thigh = 95f, shin = -45f),
            ),
            props = listOf(Prop.Dumbbell(at = Joint.HAND, alsoFar = false)),
            trace = Joint.HIP, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Stand up", startsAtTop = true, outSec = 2.0f, backSec = 1.3f,
        ),
    ),
    Exercise(
        id = "smith_squat", name = "Smith Machine Squat", pattern = MovementPattern.SQUAT,
        primary = listOf(QUADS, GLUTES), secondary = listOf(ADDUCTORS),
        equipment = setOf(SMITH_MACHINE), loadType = LoadType.BARBELL, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.KNEE),
        setup = listOf(
            "Set the bar at upper-chest height and the stoppers just below your lowest position.",
            "Bar on your upper back, feet slightly in front of the bar so you can sit straight down.",
        ),
        steps = listOf(
            "Rotate the bar to unhook it and brace.",
            "Bend knees and hips together until thighs are about parallel.",
            "Drive up evenly through both feet and re-hook the bar after the last rep.",
        ),
        mistakes = listOf("Feet directly under the bar, forcing heels up", "Bouncing off the stoppers", "Half reps"),
        breathing = "Breathe in and brace before descending; exhale through the top half of the rep.",
        safety = listOf("Set the stoppers before every set.", "The fixed bar path does not suit everyone — skip it if your knees or hips complain."),
        easierIds = listOf("leg_press", "goblet_squat"), harderIds = listOf("barbell_back_squat"),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = 0.08f, anchorY = GROUND,
            keyframes = listOf(
                Pose(torso = 4f, upperArm = -41f, forearm = 124f, thigh = 0f, shin = 0f),
                Pose(torso = 28f, upperArm = -17f, forearm = 148f, thigh = 92f, shin = -30f),
            ),
            props = listOf(Prop.Rail(0.07f, 0.25f, 0.07f, 1.0f), Prop.Barbell(at = Joint.SHOULDER, dx = -0.02f, dy = 0.01f)),
            trace = Joint.HIP, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Stand up", startsAtTop = true, outSec = 2.0f, backSec = 1.3f,
        ),
    ),
    Exercise(
        id = "hack_squat", name = "Hack Squat", pattern = MovementPattern.SQUAT,
        primary = listOf(QUADS), secondary = listOf(GLUTES, ADDUCTORS),
        equipment = setOf(HACK_SQUAT), loadType = LoadType.MACHINE, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.KNEE),
        setup = listOf(
            "Back flat against the pad, shoulders under the shoulder pads.",
            "Feet shoulder-width in the middle of the platform.",
        ),
        steps = listOf(
            "Release the safety handles and lower by bending your knees, keeping your back on the pad.",
            "Go as deep as you can while your heels stay down and lower back stays on the pad.",
            "Press through mid-foot to return, stopping just short of locking the knees hard.",
        ),
        mistakes = listOf("Heels lifting", "Lower back peeling off the pad at the bottom", "Locking knees aggressively at the top"),
        breathing = "Inhale on the way down, exhale while pressing up.",
        safety = listOf("Re-engage the safety handles before stepping out."),
        easierIds = listOf("leg_press"), harderIds = listOf("barbell_back_squat"),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = hackAnchor.x, anchorY = hackAnchor.y,
            keyframes = listOf(hackTop, hackBottom),
            props = listOf(M.railAlong(Joint.HIP, hackAnchor, hackTop, hackBottom, ext = 0.25f, dx = -0.06f), Prop.Platform(at = Joint.ANKLE, angleDeg = 80f, length = 0.2f)),
            trace = Joint.HIP, phaseOut = "Lower", phaseBack = "Press", startsAtTop = true, outSec = 2.0f, backSec = 1.3f,
        ),
    ),
    Exercise(
        id = "leg_press", name = "Leg Press", pattern = MovementPattern.SQUAT,
        primary = listOf(QUADS, GLUTES), secondary = listOf(ADDUCTORS),
        equipment = setOf(LEG_PRESS), loadType = LoadType.MACHINE, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.KNEE),
        setup = listOf(
            "Sit with your back and hips flat against the pad.",
            "Feet hip- to shoulder-width in the middle of the platform.",
        ),
        steps = listOf(
            "Release the safeties and lower the platform by bending your knees toward your chest.",
            "Stop before your lower back starts to round off the pad.",
            "Press the platform away until your legs are almost straight.",
        ),
        mistakes = listOf("Hips rolling up off the seat at the bottom", "Locking the knees out hard", "Pushing through the toes only"),
        breathing = "Inhale as the platform comes down, exhale as you press.",
        safety = listOf("Never fully lock your knees under heavy load.", "Engage the safety stops before getting out."),
        easierIds = emptyList(), harderIds = listOf("hack_squat", "barbell_back_squat"),
        motion = Motion(
            anchor = Joint.HIP, anchorX = pressAnchor.x, anchorY = pressAnchor.y,
            keyframes = listOf(pressIn, pressOut),
            props = listOf(
                Prop.Bench(x1 = -0.2f, x2 = 0.0f, height = 0.27f, backrestDeg = 50f, backX = -0.17f, backLength = 0.42f),
                Prop.Platform(at = Joint.ANKLE, angleDeg = 35f, length = 0.24f),
                M.railAlong(Joint.ANKLE, pressAnchor, pressIn, pressOut, ext = 0.1f, dx = 0.04f, dy = -0.05f),
            ),
            trace = Joint.ANKLE, phaseOut = "Press", phaseBack = "Lower", outSec = 1.3f, backSec = 2.0f,
        ),
    ),
    Exercise(
        id = "bulgarian_split_squat", name = "Bulgarian Split Squat", pattern = MovementPattern.LUNGE,
        primary = listOf(QUADS, GLUTES), secondary = listOf(ADDUCTORS),
        equipment = setOf(DUMBBELLS, BENCH), loadType = LoadType.DUMBBELL, isCompound = true, difficulty = 2,
        stress = setOf(Limitation.KNEE, Limitation.HIP), unilateral = true,
        setup = listOf(
            "Stand a long stride in front of a bench, holding dumbbells at your sides.",
            "Place the top of your rear foot on the bench.",
        ),
        steps = listOf(
            "Lower straight down until your front thigh is about parallel and the rear knee nears the floor.",
            "Keep most of your weight on the front foot.",
            "Drive through the front foot to stand. Finish all reps, then switch legs.",
        ),
        mistakes = listOf("Front foot too close to the bench", "Pushing off the back leg", "Front knee collapsing inward"),
        breathing = "Inhale on the way down, exhale as you drive up.",
        safety = listOf("Start with bodyweight until balance is solid."),
        easierIds = listOf("split_squat", "goblet_squat"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = bssAnchor.x, anchorY = bssAnchor.y,
            keyframes = listOf(bssTop, bssBottom),
            props = listOf(Prop.Box(-0.52f, -0.30f, 0.24f), Prop.Dumbbell()),
            trace = Joint.HIP, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Stand up", startsAtTop = true, outSec = 2.0f, backSec = 1.3f,
        ),
    ),
    Exercise(
        id = "split_squat", name = "Split Squat", pattern = MovementPattern.LUNGE,
        primary = listOf(QUADS, GLUTES), secondary = listOf(ADDUCTORS),
        equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.KNEE), unilateral = true,
        setup = listOf("Take a long split stance, back heel raised.", "Hold dumbbells at your sides once bodyweight is easy."),
        steps = listOf(
            "Lower straight down until the back knee is just above the floor.",
            "Keep your torso tall and front heel planted.",
            "Push through the front foot to rise. Switch legs after the set.",
        ),
        mistakes = listOf("Stance too short", "Lunging forward instead of dropping down", "Front heel lifting"),
        breathing = "Inhale down, exhale up.",
        safety = listOf("Hold onto a support for balance if needed."),
        easierIds = listOf("bodyweight_squat"), harderIds = listOf("bulgarian_split_squat"),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = splitAnchor.x, anchorY = splitAnchor.y,
            keyframes = listOf(splitTop, splitBottom),
            trace = Joint.HIP, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Stand up", startsAtTop = true, outSec = 2.0f, backSec = 1.3f,
        ),
    ),
    Exercise(
        id = "barbell_rdl", name = "Romanian Deadlift", pattern = MovementPattern.HINGE,
        primary = listOf(HAMSTRINGS, GLUTES), secondary = listOf(LOWER_BACK, FOREARMS),
        equipment = setOf(BARBELL), loadType = LoadType.BARBELL, isCompound = true, difficulty = 2,
        stress = setOf(Limitation.LOWER_BACK),
        setup = listOf("Stand tall holding the bar at hip height, hands just outside your thighs.", "Feet hip-width, knees soft."),
        steps = listOf(
            "Push your hips back and let the bar slide down your thighs, keeping it close.",
            "Keep your back flat and knees slightly bent; stop when you feel a strong hamstring stretch (usually mid-shin).",
            "Drive your hips forward to stand tall, squeezing the glutes.",
        ),
        mistakes = listOf("Rounding the lower back to reach lower", "Bar drifting away from the legs", "Turning it into a squat by bending the knees a lot"),
        breathing = "Inhale and brace at the top; exhale as you return to standing.",
        safety = listOf("Range of motion ends where your back stays flat — not at the floor."),
        easierIds = listOf("db_rdl", "hip_thrust"), harderIds = listOf("deadlift"),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = 0f, anchorY = GROUND,
            keyframes = listOf(
                Pose(torso = 0f, upperArm = 0f, forearm = 0f, thigh = 6f, shin = -4f),
                Pose(torso = 75f, upperArm = -15f, forearm = -15f, thigh = 38f, shin = -10f),
            ),
            props = listOf(Prop.Barbell(at = Joint.HAND)),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Hinge down", phaseBack = "Hips forward", startsAtTop = true, outSec = 2.0f, backSec = 1.3f,
        ),
    ),
    Exercise(
        id = "db_rdl", name = "Dumbbell Romanian Deadlift", pattern = MovementPattern.HINGE,
        primary = listOf(HAMSTRINGS, GLUTES), secondary = listOf(LOWER_BACK, FOREARMS),
        equipment = setOf(DUMBBELLS), loadType = LoadType.DUMBBELL, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.LOWER_BACK),
        setup = listOf("Hold a dumbbell in each hand in front of your thighs.", "Feet hip-width, knees soft."),
        steps = listOf(
            "Push your hips back, sliding the dumbbells down the front of your legs.",
            "Stop at a strong hamstring stretch with a flat back.",
            "Drive the hips forward to stand.",
        ),
        mistakes = listOf("Rounding the back", "Dumbbells swinging forward", "Looking up and cranking the neck"),
        breathing = "Inhale and brace at the top; exhale on the way up.",
        safety = listOf("Keep the weights close to your legs throughout."),
        easierIds = listOf("glute_bridge"), harderIds = listOf("barbell_rdl"),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = 0f, anchorY = GROUND,
            keyframes = listOf(
                Pose(torso = 0f, upperArm = 0f, forearm = 0f, thigh = 6f, shin = -4f),
                Pose(torso = 75f, upperArm = -15f, forearm = -15f, thigh = 38f, shin = -10f),
            ),
            props = listOf(Prop.Dumbbell()),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Hinge down", phaseBack = "Hips forward", startsAtTop = true, outSec = 2.0f, backSec = 1.3f,
        ),
    ),
    Exercise(
        id = "deadlift", name = "Deadlift", pattern = MovementPattern.HINGE,
        primary = listOf(GLUTES, HAMSTRINGS, LOWER_BACK), secondary = listOf(QUADS, TRAPS, FOREARMS),
        equipment = setOf(BARBELL), loadType = LoadType.BARBELL, isCompound = true, difficulty = 3,
        stress = setOf(Limitation.LOWER_BACK, Limitation.HIP),
        setup = listOf(
            "Bar over the middle of your feet, feet hip-width.",
            "Hinge down and grip just outside your shins; shins touch the bar.",
            "Pull your chest up and flatten your back until you feel tension in the bar.",
        ),
        steps = listOf(
            "Push the floor away, keeping the bar against your legs.",
            "Once the bar passes the knees, drive the hips forward to stand tall.",
            "Lower by pushing the hips back first, then bending the knees once the bar passes them.",
        ),
        mistakes = listOf("Jerking the bar off the floor", "Hips rising before the bar moves", "Leaning back at lockout"),
        breathing = "Brace before each rep from the floor; exhale at the top or after setting the bar down.",
        safety = listOf("Reset between reps if your back position slips.", "Use plates of standard diameter so the bar starts at shin height."),
        easierIds = listOf("barbell_rdl", "db_rdl"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = 0f, anchorY = GROUND,
            keyframes = listOf(
                Pose(torso = 58f, upperArm = -2f, forearm = -2f, thigh = 78f, shin = -22f),
                Pose(torso = 30f, upperArm = 0f, forearm = 0f, thigh = 30f, shin = -6f),
                Pose(torso = 0f, upperArm = 0f, forearm = 0f, thigh = 0f, shin = 0f),
            ),
            props = listOf(Prop.Barbell(at = Joint.HAND, plateRadius = 0.12f)),
            trace = Joint.HAND, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Pull", phaseBack = "Lower", outSec = 1.5f, backSec = 1.8f,
        ),
    ),
    Exercise(
        id = "hip_thrust", name = "Barbell Hip Thrust", pattern = MovementPattern.HIP_THRUST,
        primary = listOf(GLUTES), secondary = listOf(HAMSTRINGS, QUADS),
        equipment = setOf(BARBELL, BENCH), loadType = LoadType.BARBELL, isCompound = true, difficulty = 2,
        stress = setOf(Limitation.HIP),
        setup = listOf(
            "Sit on the floor with your upper back against the edge of a bench.",
            "Roll a padded bar over your hips. Feet flat, about hip-width.",
        ),
        steps = listOf(
            "Drive through your heels to lift your hips until your body is level from shoulders to knees.",
            "Keep your chin tucked and ribs down; squeeze the glutes at the top for a moment.",
            "Lower your hips under control.",
        ),
        mistakes = listOf("Arching the lower back instead of extending the hips", "Feet too far away (hamstrings take over)", "Pushing through the toes"),
        breathing = "Inhale at the bottom, exhale as you thrust up.",
        safety = listOf("Use a bar pad or folded mat across the hips."),
        easierIds = listOf("glute_bridge"), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.SHOULDER, anchorX = thrustAnchor.x, anchorY = thrustAnchor.y,
            keyframes = listOf(thrustDown, thrustUp),
            props = listOf(Prop.Bench(-0.55f, -0.30f, 0.22f), Prop.Barbell(at = Joint.HIP, dy = 0.07f, plateRadius = 0.11f)),
            trace = Joint.HIP, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Thrust", phaseBack = "Lower", outSec = 1.2f, backSec = 1.8f,
        ),
    ),
    Exercise(
        id = "glute_bridge", name = "Glute Bridge", pattern = MovementPattern.HIP_THRUST,
        primary = listOf(GLUTES), secondary = listOf(HAMSTRINGS),
        equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT, isCompound = false, difficulty = 1,
        setup = listOf("Lie on your back, knees bent, feet flat and hip-width apart.", "Arms by your sides."),
        steps = listOf(
            "Press through your heels to lift your hips until knees, hips and shoulders line up.",
            "Pause and squeeze the glutes.",
            "Lower slowly.",
        ),
        mistakes = listOf("Over-arching the lower back", "Feet too far from the hips"),
        breathing = "Exhale as you lift, inhale as you lower.",
        safety = listOf("Hold a dumbbell on the hips to progress."),
        easierIds = emptyList(), harderIds = listOf("hip_thrust"),
        motion = Motion(
            anchor = Joint.SHOULDER, anchorX = bridgeAnchor.x, anchorY = bridgeAnchor.y,
            keyframes = listOf(bridgeDown, bridgeUp),
            trace = Joint.HIP, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lift", phaseBack = "Lower", outSec = 1.2f, backSec = 1.8f,
        ),
    ),
    Exercise(
        id = "leg_extension", name = "Leg Extension", pattern = MovementPattern.KNEE_EXTENSION,
        primary = listOf(QUADS), equipment = setOf(LEG_EXTENSION), loadType = LoadType.MACHINE,
        isCompound = false, difficulty = 1, stress = setOf(Limitation.KNEE),
        setup = listOf("Adjust the back pad so your knees line up with the machine's pivot.", "Ankle pad sits just above your feet."),
        steps = listOf("Straighten your knees to lift the pad.", "Pause briefly at the top.", "Lower slowly until knees are bent about 90°."),
        mistakes = listOf("Kicking the weight up", "Hips lifting off the seat", "Dropping the weight"),
        breathing = "Exhale as you extend, inhale as you lower.",
        safety = listOf("Use a comfortable range if your knees are sensitive."),
        easierIds = emptyList(), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.HIP, anchorX = 0f, anchorY = 0.42f,
            keyframes = listOf(
                Pose(torso = -10f, upperArm = -10f, forearm = 30f, thigh = 90f, shin = 0f, foot = 0f),
                Pose(torso = -10f, upperArm = -10f, forearm = 30f, thigh = 90f, shin = 82f, foot = -40f),
            ),
            props = listOf(Prop.Bench(-0.12f, 0.2f, 0.38f, backrestDeg = 10f, backX = -0.1f), Prop.Pad(at = Joint.ANKLE, dx = 0.025f)),
            trace = Joint.ANKLE, phaseOut = "Extend", phaseBack = "Lower",
        ),
    ),
    Exercise(
        id = "seated_leg_curl", name = "Seated Leg Curl", pattern = MovementPattern.KNEE_FLEXION,
        primary = listOf(HAMSTRINGS), secondary = listOf(CALVES), equipment = setOf(LEG_CURL), loadType = LoadType.MACHINE,
        isCompound = false, difficulty = 1, stress = setOf(Limitation.KNEE),
        setup = listOf("Knees in line with the machine pivot, lower pad just above your heels.", "Lock the thigh pad down firmly on your thighs."),
        steps = listOf("Curl your heels down and back as far as you can.", "Squeeze briefly.", "Return slowly until your legs are nearly straight."),
        mistakes = listOf("Letting the weight stack slam", "Lifting the hips", "Short, bouncy reps"),
        breathing = "Exhale as you curl, inhale as you return.",
        safety = listOf("Thigh pad should be snug so the knees don't lift."),
        easierIds = emptyList(), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.HIP, anchorX = 0f, anchorY = 0.42f,
            keyframes = listOf(
                Pose(torso = -12f, upperArm = 10f, forearm = 70f, thigh = 90f, shin = 80f, foot = -50f),
                Pose(torso = -12f, upperArm = 10f, forearm = 70f, thigh = 90f, shin = -15f, foot = 10f),
            ),
            props = listOf(
                Prop.Bench(-0.12f, 0.2f, 0.38f, backrestDeg = 12f, backX = -0.1f),
                Prop.Pad(at = Joint.ANKLE, dx = -0.03f),
                Prop.Pad(at = Joint.KNEE, dx = -0.03f, dy = 0.05f, radius = 0.03f),
            ),
            trace = Joint.ANKLE, phaseOut = "Curl", phaseBack = "Return",
        ),
    ),
    Exercise(
        id = "standing_calf_raise", name = "Standing Calf Raise", pattern = MovementPattern.CALF,
        primary = listOf(CALVES), equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT,
        isCompound = false, difficulty = 1,
        setup = listOf("Stand with the balls of your feet on a step, heels hanging off.", "Hold a rail for balance; hold a dumbbell to add load."),
        steps = listOf("Lower your heels for a deep stretch.", "Rise onto your toes as high as you can.", "Pause at the top, then lower slowly."),
        mistakes = listOf("Bouncing at the bottom", "Bending the knees to help", "Partial range"),
        breathing = "Breathe steadily; exhale on the way up.",
        safety = listOf("Hold onto something stable."),
        easierIds = emptyList(), harderIds = emptyList(),
        motion = Motion(
            anchor = Joint.TOE, anchorX = 0.08f, anchorY = 0.005f,
            keyframes = listOf(
                Pose(torso = 0f, upperArm = 0f, forearm = 0f, thigh = 0f, shin = 0f, foot = 0f),
                Pose(torso = 0f, upperArm = 0f, forearm = 0f, thigh = 0f, shin = 0f, foot = 42f),
            ),
            trace = Joint.ANKLE, phaseOut = "Rise", phaseBack = "Lower", outSec = 1.0f, backSec = 1.8f,
        ),
    ),
    Exercise(
        id = "bodyweight_squat", name = "Bodyweight Squat", pattern = MovementPattern.SQUAT,
        primary = listOf(QUADS, GLUTES), secondary = listOf(ADDUCTORS),
        equipment = setOf(BODYWEIGHT), loadType = LoadType.BODYWEIGHT, isCompound = true, difficulty = 1,
        stress = setOf(Limitation.KNEE),
        setup = listOf("Feet shoulder-width, toes slightly out.", "Arms reach forward for balance."),
        steps = listOf("Sit down between your heels, chest up.", "Go as deep as you can with heels down.", "Stand up by pushing the floor away."),
        mistakes = listOf("Heels lifting", "Knees caving in", "Rushing the descent"),
        breathing = "Inhale down, exhale up.",
        safety = listOf("Squat to a chair or box to control depth when starting out."),
        easierIds = emptyList(), harderIds = listOf("goblet_squat", "split_squat"),
        motion = Motion(
            anchor = Joint.ANKLE, anchorX = 0f, anchorY = GROUND,
            keyframes = listOf(
                Pose(torso = 2f, upperArm = 88f, forearm = 88f, thigh = 0f, shin = 0f),
                Pose(torso = 30f, upperArm = 82f, forearm = 82f, thigh = 96f, shin = -42f),
            ),
            trace = Joint.HIP, floorContacts = setOf(Joint.ANKLE),
            phaseOut = "Lower", phaseBack = "Stand up", startsAtTop = true, outSec = 1.8f, backSec = 1.2f,
        ),
    ),
)
