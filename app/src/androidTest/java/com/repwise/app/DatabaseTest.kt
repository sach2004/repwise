package com.repwise.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.repwise.app.data.db.*
import com.repwise.app.data.repo.AppJson
import com.repwise.app.data.repo.BackupFile
import com.repwise.app.data.repo.BackupRepository
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.domain.engine.ProgramGenerator
import com.repwise.app.domain.model.Program
import com.repwise.app.domain.model.UserProfile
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

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: AppDatabase
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before fun setUp() { db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build() }
    @After fun tearDown() = db.close()

    private suspend fun seedSession(status: String = SessionStatus.COMPLETED, startedAt: Long = 1_000L): Pair<Long, Long> {
        val w = db.workoutDao()
        val sid = w.insertSession(SessionEntity(programId = 1, dayIndex = 0, dayName = "Upper A", startedAt = startedAt, endedAt = startedAt + 3_600_000, status = status, plannedMinutes = 60))
        val eid = w.insertExercises(listOf(SessionExerciseEntity(sessionId = sid, position = 0, exerciseId = "barbell_bench_press", targetSets = 3, repMin = 8, repMax = 12, rirMin = 1, rirMax = 3, restSec = 120, priority = 1, warmupSets = 0, timed = false, cardioMinutes = 0))).first()
        listOf(12, 11, 10).forEachIndexed { i, r -> w.insertSet(SetLogEntity(sessionExerciseId = eid, setIndex = i + 1, weightKg = 60.0, reps = r, completedAt = startedAt + i)) }
        return sid to eid
    }

    @Test fun programRoundTripsThroughJson() = runTest {
        val program = ProgramGenerator().generate(UserProfile(daysPerWeek = 4, trainingDays = setOf(1, 2, 4, 5)))
        db.programDao().replaceActive(ProgramEntity(createdAt = 1, active = true, json = AppJson.encodeToString(Program.serializer(), program)))
        val stored = db.programDao().active()!!
        assertEquals(program, AppJson.decodeFromString(Program.serializer(), stored.json))
    }

    @Test fun replaceActiveKeepsOnlyOneActiveProgram() = runTest {
        db.programDao().replaceActive(ProgramEntity(createdAt = 1, active = true, json = "{}"))
        val second = db.programDao().replaceActive(ProgramEntity(createdAt = 2, active = true, json = "{}"))
        assertEquals(second, db.programDao().active()!!.id)
        assertEquals(1, db.programDao().all().count { it.active })
    }

    @Test fun historyIncludesOnlyCompletedSessionsNewestFirst() = runTest {
        seedSession(startedAt = 1_000)
        seedSession(startedAt = 5_000)
        seedSession(status = SessionStatus.IN_PROGRESS, startedAt = 9_000)
        val h = db.workoutDao().historyFor("barbell_bench_press")
        assertEquals(6, h.size)
        assertEquals(5_000, h.first().startedAt)
        assertTrue(h.all { it.status == SessionStatus.COMPLETED })
    }

    @Test fun deletingSessionCascadesToSets() = runTest {
        val (sid, _) = seedSession()
        db.workoutDao().deleteSession(sid)
        assertTrue(db.workoutDao().allSets().isEmpty())
        assertTrue(db.workoutDao().allExercises().isEmpty())
    }

    @Test fun inProgressSessionIsObservable() = runTest {
        assertNull(db.workoutDao().observeInProgress().first())
        seedSession(status = SessionStatus.IN_PROGRESS)
        assertNotNull(db.workoutDao().observeInProgress().first())
    }

    @Test fun waterUndoRemovesOnlyLastEntry() = runTest {
        val n = db.nutritionDao()
        n.insertWater(WaterLogEntity(epochDay = 10, ml = 250, at = 1))
        n.insertWater(WaterLogEntity(epochDay = 10, ml = 500, at = 2))
        n.undoLastWater(10)
        assertEquals(250, n.observeWater(10).first())
    }

    @Test fun oneWeightPerDay() = runTest {
        val b = db.bodyDao()
        b.upsertWeight(BodyWeightEntity(epochDay = 5, kg = 80.0))
        val existing = b.weightOn(5)!!
        b.upsertWeight(existing.copy(kg = 79.5))
        assertEquals(listOf(79.5), b.observeWeights().first().map { it.kg })
    }

    @Test fun backupValidationRejectsInconsistentData() = runTest {
        val repo = BackupRepository(db, SettingsStore(context), context)
        seedSession()
        val good = repo.buildBackup()
        assertNull(repo.validate(good))
        val broken = good.copy(sets = good.sets + SetLogEntity(id = 999, sessionExerciseId = 12345, setIndex = 1, weightKg = 10.0, reps = 5, completedAt = 0))
        assertNotNull(repo.validate(broken))
        assertNotNull(repo.validate(good.copy(format = "something-else")))
        assertNotNull(repo.validate(good.copy(version = BackupFile.VERSION + 1)))
    }

    @Test fun backupRestoreReplacesData() = runTest {
        val repo = BackupRepository(db, SettingsStore(context), context)
        seedSession()
        val backup = repo.buildBackup()
        db.maintenanceDao().clearAll()
        db.nutritionDao().insertWater(WaterLogEntity(epochDay = 1, ml = 100, at = 1))
        repo.restore(backup)
        assertEquals(1, db.workoutDao().allSessions().size)
        assertTrue(db.nutritionDao().allWater().isEmpty())
    }
}
