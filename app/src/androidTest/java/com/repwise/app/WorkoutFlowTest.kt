package com.repwise.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.repwise.app.data.db.AppDatabase
import com.repwise.app.data.db.SessionStatus
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.data.repo.ProgramRepository
import com.repwise.app.data.repo.WorkoutRepository
import com.repwise.app.domain.model.UserProfile
import com.repwise.app.notifications.RestTimerScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.work.testing.WorkManagerTestInitHelper

/** End-to-end data flow: generate → start → log → finish → progression on the next session. */
@RunWith(AndroidJUnit4::class)
class WorkoutFlowTest {
    private lateinit var db: AppDatabase
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var programs: ProgramRepository
    private lateinit var workouts: WorkoutRepository

    @Before fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val store = SettingsStore(context)
        programs = ProgramRepository(db, store)
        workouts = WorkoutRepository(db, RestTimerScheduler(context))
    }
    @After fun tearDown() = db.close()

    private val profile = UserProfile(daysPerWeek = 3, trainingDays = setOf(1, 3, 5), sessionMinutes = 60, onboardingComplete = true)

    @Test fun fullSessionThenProgressionSuggestsMoreWeight() = runTest {
        val p = programs.regenerate(profile)
        val sid = workouts.startSession(p, 0, 60, null)
        val rows = db.workoutDao().exercises(sid)
        assertTrue(rows.isNotEmpty())
        val first = rows.first { !it.timed && it.cardioMinutes == 0 }
        assertNotNull("first session should explain how to calibrate", first.suggestion)
        repeat(first.targetSets) { workouts.logSet(first.id, 40.0, first.repMax, 2, false) }
        val summary = workouts.finish(sid)!!
        assertEquals(first.targetSets, summary.workingSets)

        // Rotation: next session is day 1; jump back to day 0 by finishing the rest of the week.
        assertEquals(1, programs.nextDayIndex(p))
        val sid2 = workouts.startSession(p, 0, 60, null)
        val again = db.workoutDao().exercises(sid2).first { it.exerciseId == first.exerciseId }
        assertTrue("suggested ${again.suggestedKg}", (again.suggestedKg ?: 0.0) > 40.0)
    }

    @Test fun shortSessionKeepsMainLifts() = runTest {
        val p = programs.regenerate(profile)
        val plan = workouts.plan(p, 0, 20, null)
        assertTrue(plan.exercises.count { it.priority == 1 } >= 2)
        assertTrue(plan.changes.isNotEmpty())
    }

    @Test fun accidentalFinishCanBeReopened() = runTest {
        val p = programs.regenerate(profile)
        val sid = workouts.startSession(p, 0, 60, null)
        workouts.finish(sid)
        assertNull(db.workoutDao().inProgress())
        workouts.reopen(sid)
        assertEquals(SessionStatus.IN_PROGRESS, db.workoutDao().session(sid)!!.status)
    }

    @Test fun startingTwiceResumesTheSameSession() = runTest {
        val p = programs.regenerate(profile)
        val a = workouts.startSession(p, 0, 60, null)
        val b = workouts.startSession(p, 1, 60, null)
        assertEquals(a, b)
    }

    @Test fun substituteKeepsPrescriptionAndRecordsOriginal() = runTest {
        val p = programs.regenerate(profile)
        val sid = workouts.startSession(p, 0, 60, null)
        val row = db.workoutDao().exercises(sid).first { it.exerciseId == "goblet_squat" || it.priority == 1 }
        workouts.substitute(row.id, "leg_press")
        val updated = db.workoutDao().exercise(row.id)!!
        assertEquals("leg_press", updated.exerciseId)
        assertEquals(row.exerciseId, updated.substitutedFrom)
        assertEquals(row.targetSets, updated.targetSets)
    }

    @Test fun programChangeKeepsHistory() = runTest {
        val p = programs.regenerate(profile)
        val sid = workouts.startSession(p, 0, 60, null)
        val row = db.workoutDao().exercises(sid).first()
        workouts.logSet(row.id, 20.0, 10, null, false)
        workouts.finish(sid)
        programs.regenerate(profile.copy(daysPerWeek = 4, trainingDays = setOf(1, 2, 4, 5)))
        assertNotNull(workouts.history(row.exerciseId).firstOrNull())
        assertEquals(1, workouts.completedSessions.first().size)
    }
}
