package com.repwise.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Sex(val label: String) { MALE("Male"), FEMALE("Female"), UNSPECIFIED("Prefer not to say") }

@Serializable
enum class Experience(val label: String, val blurb: String) {
    BEGINNER("Beginner", "Less than ~6 months of consistent lifting"),
    INTERMEDIATE("Intermediate", "6 months – 3 years, comfortable with the main lifts"),
    ADVANCED("Advanced", "3+ years of structured training, progress has slowed"),
}

@Serializable
enum class Goal(val label: String) {
    HYPERTROPHY("Build muscle size"),
    STRENGTH("Get stronger"),
    FAT_LOSS("Lose fat"),
    GENERAL_FITNESS("General fitness"),
    MUSCLE_GAIN("Gain weight & muscle"),
    RECOMPOSITION("Body recomposition"),
    ATHLETIC("Athletic performance"),
    ENDURANCE("Improve endurance");

    val isHypertrophyOriented: Boolean
        get() = this == HYPERTROPHY || this == MUSCLE_GAIN || this == RECOMPOSITION
}

@Serializable
enum class Location(val label: String) { GYM("Gym"), HOME("Home") }

@Serializable
enum class Equipment(val label: String) {
    BARBELL("Barbell & plates"),
    SQUAT_RACK("Squat rack"),
    BENCH("Adjustable bench"),
    DUMBBELLS("Dumbbells"),
    CABLE("Cable station"),
    SMITH_MACHINE("Smith machine"),
    LEG_PRESS("Leg press"),
    HACK_SQUAT("Hack squat"),
    LEG_EXTENSION("Leg extension"),
    LEG_CURL("Leg curl"),
    LAT_PULLDOWN("Lat pulldown"),
    ROW_MACHINE("Seated row / cable row"),
    CHEST_PRESS_MACHINE("Chest press machine"),
    PEC_DECK("Pec deck / fly machine"),
    PULL_UP_BAR("Pull-up bar"),
    DIP_BARS("Dip bars"),
    EZ_BAR("EZ curl bar"),
    BANDS("Resistance bands"),
    KETTLEBELL("Kettlebell"),
    TREADMILL("Treadmill"),
    BIKE("Stationary bike"),
    BODYWEIGHT("Bodyweight (always available)");

    companion object {
        val FULL_GYM: Set<Equipment> = entries.toSet()
        val HOME_DEFAULT: Set<Equipment> = setOf(BODYWEIGHT, DUMBBELLS, BANDS)
    }
}

@Serializable
enum class Muscle(val label: String) {
    CHEST("Chest"), FRONT_DELTS("Front delts"), SIDE_DELTS("Side delts"), REAR_DELTS("Rear delts"),
    LATS("Lats"), UPPER_BACK("Upper back"), TRAPS("Traps"), LOWER_BACK("Lower back"),
    BICEPS("Biceps"), TRICEPS("Triceps"), FOREARMS("Forearms"),
    ABS("Abs"), OBLIQUES("Obliques"),
    QUADS("Quads"), HAMSTRINGS("Hamstrings"), GLUTES("Glutes"), ADDUCTORS("Adductors"), CALVES("Calves");

    companion object {
        /** Muscles whose weekly volume the planner tracks and balances. */
        val TRACKED: List<Muscle> = listOf(
            CHEST, LATS, UPPER_BACK, FRONT_DELTS, SIDE_DELTS, REAR_DELTS,
            BICEPS, TRICEPS, QUADS, HAMSTRINGS, GLUTES, CALVES, ABS,
        )
    }
}

@Serializable
enum class MovementPattern(val label: String) {
    SQUAT("Squat"), HINGE("Hinge"), LUNGE("Single-leg"), KNEE_EXTENSION("Knee extension"),
    KNEE_FLEXION("Knee flexion"), HIP_THRUST("Hip extension"), CALF("Calf"),
    HORIZONTAL_PUSH("Horizontal push"), INCLINE_PUSH("Incline push"), VERTICAL_PUSH("Vertical push"),
    CHEST_FLY("Chest fly"), HORIZONTAL_PULL("Horizontal pull"), VERTICAL_PULL("Vertical pull"),
    LATERAL_RAISE("Lateral raise"), REAR_DELT("Rear delt"), ELBOW_FLEXION("Elbow flexion"),
    ELBOW_EXTENSION("Elbow extension"), CORE_FLEXION("Core flexion"), CORE_STABILITY("Core stability"),
    CARDIO("Cardio");
}

/** Body areas a user may voluntarily ask the planner to go easy on. Never used for diagnosis. */
@Serializable
enum class Limitation(val label: String) {
    KNEE("Knees"), LOWER_BACK("Lower back"), SHOULDER("Shoulders"),
    ELBOW("Elbows"), WRIST("Wrists"), HIP("Hips");
}

@Serializable
enum class ActivityLevel(val label: String, val description: String, val factor: Double) {
    SEDENTARY("Mostly sitting", "Desk job, little walking", 1.2),
    LIGHT("Lightly active", "On your feet sometimes, 5–7k steps", 1.375),
    MODERATE("Moderately active", "Regular walking or active job, 7–10k steps", 1.55),
    VERY("Very active", "Physical job or 10k+ steps plus training", 1.725),
    EXTRA("Extremely active", "Hard physical labour or twice-daily training", 1.9),
}

@Serializable
enum class DietType(val label: String) {
    NON_VEGETARIAN("Non-vegetarian"), EGGETARIAN("Vegetarian + eggs"),
    VEGETARIAN("Vegetarian"), VEGAN("Vegan"),
}

@Serializable
enum class CardioPreference(val label: String) {
    NONE("No cardio"), WALKING("Walking / incline walk"), CYCLING("Cycling"), ANY("Whatever is available"),
}

@Serializable
enum class SplitType(val label: String) {
    FULL_BODY("Full body"),
    UPPER_LOWER("Upper / Lower"),
    UPPER_LOWER_PPL("Upper / Lower + Push / Pull / Legs"),
    PUSH_PULL_LEGS("Push / Pull / Legs"),
}

@Serializable
enum class SplitPreference(val label: String) {
    AUTO("Let Repwise choose"),
    FULL_BODY("Full body"),
    UPPER_LOWER("Upper / Lower"),
    PUSH_PULL_LEGS("Push / Pull / Legs"),
}

@Serializable
enum class DayType(val label: String) {
    FULL_A("Full Body A"), FULL_B("Full Body B"), FULL_C("Full Body C"),
    UPPER_A("Upper A"), UPPER_B("Upper B"), LOWER_A("Lower A"), LOWER_B("Lower B"),
    PUSH("Push"), PULL("Pull"), LEGS("Legs"),
}

@Serializable
enum class MealType(val label: String) { BREAKFAST("Breakfast"), LUNCH("Lunch"), DINNER("Dinner"), SNACK("Snacks") }

@Serializable
enum class TrainingTime(val label: String) { MORNING("Morning"), MIDDAY("Midday"), EVENING("Evening"), VARIES("It varies") }
