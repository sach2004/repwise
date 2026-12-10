package com.repwise.app.domain.engine

import com.repwise.app.domain.model.DayType
import com.repwise.app.domain.model.DayType.*
import com.repwise.app.domain.model.MovementPattern
import com.repwise.app.domain.model.MovementPattern.*
import com.repwise.app.domain.model.SplitPreference
import com.repwise.app.domain.model.SplitType
import com.repwise.app.domain.model.UserProfile

/** A movement slot in a day template. Lower priority number = more important. */
data class Slot(val pattern: MovementPattern, val priority: Int, val fallback: MovementPattern? = null)

object SplitTemplates {

    val templates: Map<DayType, List<Slot>> = mapOf(
        FULL_A to listOf(
            Slot(SQUAT, 1), Slot(HORIZONTAL_PUSH, 1), Slot(VERTICAL_PULL, 1, HORIZONTAL_PULL),
            Slot(HINGE, 2, HIP_THRUST), Slot(LATERAL_RAISE, 3), Slot(ELBOW_EXTENSION, 3), Slot(CORE_STABILITY, 4),
        ),
        FULL_B to listOf(
            Slot(HINGE, 1, HIP_THRUST), Slot(INCLINE_PUSH, 1, VERTICAL_PUSH), Slot(HORIZONTAL_PULL, 1),
            Slot(LUNGE, 2, SQUAT), Slot(ELBOW_FLEXION, 3), Slot(CALF, 3), Slot(CORE_FLEXION, 4),
        ),
        FULL_C to listOf(
            Slot(SQUAT, 1, LUNGE), Slot(VERTICAL_PUSH, 1, HORIZONTAL_PUSH), Slot(VERTICAL_PULL, 1, HORIZONTAL_PULL),
            Slot(HIP_THRUST, 2, HINGE), Slot(REAR_DELT, 3), Slot(KNEE_FLEXION, 3, HINGE), Slot(ELBOW_FLEXION, 4),
        ),
        UPPER_A to listOf(
            Slot(HORIZONTAL_PUSH, 1), Slot(HORIZONTAL_PULL, 1), Slot(VERTICAL_PUSH, 2, INCLINE_PUSH),
            Slot(VERTICAL_PULL, 2, HORIZONTAL_PULL), Slot(LATERAL_RAISE, 3), Slot(ELBOW_FLEXION, 3), Slot(ELBOW_EXTENSION, 3),
        ),
        UPPER_B to listOf(
            Slot(VERTICAL_PULL, 1, HORIZONTAL_PULL), Slot(INCLINE_PUSH, 1, HORIZONTAL_PUSH), Slot(HORIZONTAL_PULL, 2),
            Slot(CHEST_FLY, 3, HORIZONTAL_PUSH), Slot(REAR_DELT, 3), Slot(LATERAL_RAISE, 3), Slot(ELBOW_EXTENSION, 3),
            Slot(ELBOW_FLEXION, 4),
        ),
        LOWER_A to listOf(
            Slot(SQUAT, 1), Slot(HINGE, 1, HIP_THRUST), Slot(LUNGE, 2), Slot(KNEE_FLEXION, 2, HINGE),
            Slot(CALF, 3), Slot(CORE_STABILITY, 4),
        ),
        LOWER_B to listOf(
            Slot(HINGE, 1, HIP_THRUST), Slot(SQUAT, 1, LUNGE), Slot(KNEE_EXTENSION, 2, LUNGE), Slot(HIP_THRUST, 2),
            Slot(KNEE_FLEXION, 3), Slot(CALF, 3), Slot(CORE_FLEXION, 4),
        ),
        PUSH to listOf(
            Slot(HORIZONTAL_PUSH, 1), Slot(VERTICAL_PUSH, 1, INCLINE_PUSH), Slot(INCLINE_PUSH, 2, HORIZONTAL_PUSH),
            Slot(LATERAL_RAISE, 2), Slot(CHEST_FLY, 3), Slot(ELBOW_EXTENSION, 3),
        ),
        PULL to listOf(
            Slot(VERTICAL_PULL, 1, HORIZONTAL_PULL), Slot(HORIZONTAL_PULL, 1), Slot(HORIZONTAL_PULL, 2),
            Slot(REAR_DELT, 3), Slot(ELBOW_FLEXION, 3), Slot(ELBOW_FLEXION, 4),
        ),
        LEGS to listOf(
            Slot(SQUAT, 1), Slot(HINGE, 1, HIP_THRUST), Slot(LUNGE, 2), Slot(KNEE_EXTENSION, 3, LUNGE),
            Slot(KNEE_FLEXION, 3), Slot(CALF, 3), Slot(CORE_FLEXION, 4),
        ),
    )

    val focus: Map<DayType, String> = mapOf(
        FULL_A to "Squat · Press · Pull-down", FULL_B to "Hinge · Incline press · Row",
        FULL_C to "Squat · Overhead press · Glutes", UPPER_A to "Chest · Back · Arms",
        UPPER_B to "Back · Upper chest · Shoulders", LOWER_A to "Quads · Hamstrings",
        LOWER_B to "Glutes · Hamstrings · Quads", PUSH to "Chest · Shoulders · Triceps",
        PULL to "Back · Rear delts · Biceps", LEGS to "Quads · Glutes · Hamstrings",
    )

    data class SplitChoice(val split: SplitType, val rotation: List<DayType>, val reason: String)

    fun choose(p: UserProfile): SplitChoice {
        val d = p.daysPerWeek.coerceIn(1, 6)
        val pref = p.splitPreference
        fun full(n: Int) = List(n) { listOf(FULL_A, FULL_B, FULL_C)[it % 3] }

        if (pref == SplitPreference.FULL_BODY || d <= 3 && pref != SplitPreference.UPPER_LOWER && pref != SplitPreference.PUSH_PULL_LEGS) {
            val reason = when {
                pref == SplitPreference.FULL_BODY -> "You asked for full-body sessions: every session trains the whole body, so each muscle is hit $d× a week."
                d <= 2 -> "With $d day${if (d > 1) "s" else ""} a week, full-body sessions are the only way to train every muscle more than once. Expect slower progress than with 3+ days."
                else -> "Three full-body sessions train every major muscle three times a week — comfortably above the twice-weekly minimum that research and ACSM recommend."
            }
            return SplitChoice(SplitType.FULL_BODY, full(d), reason)
        }
        if (pref == SplitPreference.UPPER_LOWER || (pref == SplitPreference.AUTO && d == 4)) {
            val rot = when (d) {
                1 -> listOf(FULL_A)
                2 -> listOf(UPPER_A, LOWER_A)
                3 -> listOf(UPPER_A, LOWER_A, FULL_B)
                4 -> listOf(UPPER_A, LOWER_A, UPPER_B, LOWER_B)
                5 -> listOf(UPPER_A, LOWER_A, UPPER_B, LOWER_B, FULL_A)
                else -> listOf(UPPER_A, LOWER_A, UPPER_B, LOWER_B, UPPER_A, LOWER_A)
            }
            val reason = if (d >= 4) "An upper/lower split trains every muscle twice a week while keeping each session focused and manageable."
            else "Upper/lower as requested; with $d days some muscles are trained less than twice a week."
            return SplitChoice(SplitType.UPPER_LOWER, rot, reason)
        }
        if (pref == SplitPreference.PUSH_PULL_LEGS || d == 6) {
            val rot = when {
                d >= 6 -> listOf(PUSH, PULL, LEGS, PUSH, PULL, LEGS)
                d == 5 -> listOf(PUSH, PULL, LEGS, UPPER_A, LOWER_A)
                else -> listOf(PUSH, PULL, LEGS).take(d.coerceAtLeast(1)).let { if (d == 4) it + UPPER_A else it }
            }
            val reason = if (d >= 6) "Push/pull/legs run twice a week gives each muscle two sessions with plenty of recovery between them."
            else "Push/pull/legs as requested. With fewer than 6 days, each muscle is trained about once or twice a week."
            return SplitChoice(SplitType.PUSH_PULL_LEGS, rot, reason)
        }
        // AUTO with 5 days
        return SplitChoice(
            SplitType.UPPER_LOWER_PPL,
            listOf(UPPER_A, LOWER_A, PUSH, PULL, LEGS),
            "Five days works best as upper/lower plus push/pull/legs: every muscle is trained twice, with focused sessions.",
        )
    }
}
