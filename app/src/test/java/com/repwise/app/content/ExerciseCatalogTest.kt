package com.repwise.app.content

import com.repwise.app.animation.model.Body
import com.repwise.app.animation.model.Joint
import com.repwise.app.animation.model.Kinematics
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.content.learn.Articles
import com.repwise.app.domain.model.MovementPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ExerciseCatalogTest {
    private val all = ExerciseCatalog.all

    @Test fun idsAreUniqueAndCatalogIsLarge() {
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertTrue(all.size >= 50)
    }

    @Test fun everyExerciseHasCompleteInstructionalContent() {
        all.forEach {
            assertTrue(it.id, it.setup.isNotEmpty() && it.steps.size >= 2 && it.mistakes.isNotEmpty())
            assertTrue(it.id, it.breathing.isNotBlank() && it.safety.isNotEmpty() && it.primary.isNotEmpty())
        }
    }

    @Test fun alternativesPointToRealExercises() {
        all.forEach { e -> (e.easierIds + e.harderIds).forEach { assertNotNull("${e.id} → $it", ExerciseCatalog.get(it)) } }
    }

    @Test fun animationsRespectJointLimits() {
        all.forEach { e ->
            e.motion.keyframes.forEachIndexed { i, p ->
                val v = Kinematics.limitViolations(p, e.motion.view)
                assertTrue("${e.id} kf$i: $v", v.isEmpty())
            }
        }
    }

    @Test fun feetStayOnTheFloorWhereRequired() {
        all.forEach { e ->
            e.motion.frames.forEach { p ->
                val j = Kinematics.solve(p, e.motion.anchorFor(), e.motion.view)
                e.motion.floorContacts.forEach { c ->
                    val expected = if (c == Joint.ANKLE || c == Joint.ANKLE_FAR) Body.ANKLE_HEIGHT else 0.02f
                    assertTrue("${e.id} $c y=${j.getValue(c).y}", abs(j.getValue(c).y - expected) <= 0.03f)
                }
            }
        }
    }

    @Test fun interpolationIsContinuous() {
        all.forEach { e ->
            var prev = Kinematics.solve(e.motion.poseAt(0f), e.motion.anchorFor(), e.motion.view)
            for (k in 1..60) {
                val cur = Kinematics.solve(e.motion.poseAt(k / 60f), e.motion.anchorFor(), e.motion.view)
                Joint.entries.forEach { j ->
                    val d = (cur.getValue(j) - prev.getValue(j)).length()
                    assertTrue("${e.id} ${j} jumped $d at step $k", d < 0.08f)
                }
                prev = cur
            }
        }
    }

    @Test fun everyTrainingPatternHasAtLeastOneBodyweightOrDumbbellOption() {
        val homeFriendly = MovementPattern.entries.filter { it != MovementPattern.CARDIO && it != MovementPattern.CHEST_FLY && it != MovementPattern.KNEE_EXTENSION && it != MovementPattern.KNEE_FLEXION && it != MovementPattern.REAR_DELT }
        homeFriendly.forEach { p ->
            assertTrue("no home option for $p", ExerciseCatalog.byPattern(p).any { e -> e.equipment.all { it.name in setOf("BODYWEIGHT", "DUMBBELLS", "BENCH", "BANDS") } })
        }
    }

    @Test fun articlesHaveReferences() {
        assertTrue(Articles.all.size >= 10)
        Articles.all.forEach { assertTrue(it.id, it.references.isNotEmpty() && it.sections.isNotEmpty()) }
    }
}
