package com.repwise.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.repwise.app.MainActivity
import com.repwise.app.R
import com.repwise.app.data.db.AppDatabase
import com.repwise.app.data.prefs.ReminderSettings
import com.repwise.app.data.prefs.SettingsStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Updated from the main thread by a ProcessLifecycleOwner observer; read by workers. */
object AppForeground {
    @Volatile var isForeground: Boolean = false
}

object Channels {
    const val WORKOUT = "workout"
    const val NUTRITION = "nutrition"
    const val PROGRESS = "progress"
    const val TIMER = "timer"

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(WORKOUT, context.getString(R.string.channel_workout), NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(NUTRITION, context.getString(R.string.channel_nutrition), NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(PROGRESS, context.getString(R.string.channel_progress), NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(TIMER, context.getString(R.string.channel_timer), NotificationManager.IMPORTANCE_HIGH),
            ),
        )
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun post(context: Context, id: Int, channel: String, title: String, text: String) {
        if (!canPost(context)) return
        val intent = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(intent)
            .setPriority(if (channel == TIMER) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try { NotificationManagerCompat.from(context).notify(id, n) } catch (_: SecurityException) { }
    }
}

// ---- Rest timer ---------------------------------------------------------------------------

@Singleton
class RestTimerScheduler @Inject constructor(@ApplicationContext private val context: Context) {
    private val name = "rest_timer"
    fun schedule(seconds: Int) {
        val req = OneTimeWorkRequestBuilder<RestTimerWorker>().setInitialDelay(seconds.toLong().coerceAtLeast(1), TimeUnit.SECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, req)
    }
    fun cancel() { WorkManager.getInstance(context).cancelUniqueWork(name) }
}

/** Posts "rest over" only when the app is in the background; in the foreground the screen handles it. */
class RestTimerWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!AppForeground.isForeground) {
            Channels.post(applicationContext, 1001, Channels.TIMER, "Rest is over", "Time for your next set.")
        }
        return Result.success()
    }
}

// ---- Reminders ----------------------------------------------------------------------------

enum class ReminderType { WORKOUT, MEAL, HYDRATION, WEIGH_IN, WEEKLY_SUMMARY }

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkerEntryPoint {
    fun settings(): SettingsStore
    fun database(): AppDatabase
}

object ReminderMath {
    /** Next occurrence strictly after [now] of [minuteOfDay] on any of [days] (ISO 1..7; empty = every day). */
    fun next(now: LocalDateTime, minuteOfDay: Int, days: Set<Int> = emptySet()): LocalDateTime {
        val time = LocalTime.of((minuteOfDay / 60).coerceIn(0, 23), minuteOfDay % 60)
        for (i in 0..7) {
            val d = now.toLocalDate().plusDays(i.toLong())
            val candidate = LocalDateTime.of(d, time)
            if (candidate.isAfter(now) && (days.isEmpty() || d.dayOfWeek.value in days)) return candidate
        }
        return LocalDateTime.of(now.toLocalDate().plusDays(1), time)
    }

    /** Next hydration nudge inside the waking window, spaced by [interval] minutes. */
    fun nextHydration(now: LocalDateTime, start: Int, end: Int, interval: Int): LocalDateTime {
        val slots = generateSequence(start) { it + interval.coerceAtLeast(60) }.takeWhile { it <= end }.toList()
        for (dayOffset in 0..1) {
            val d = now.toLocalDate().plusDays(dayOffset.toLong())
            slots.forEach { m ->
                val t = LocalDateTime.of(d, LocalTime.of(m / 60, m % 60))
                if (t.isAfter(now)) return t
            }
        }
        return LocalDateTime.of(now.toLocalDate().plusDays(1), LocalTime.of(start / 60, start % 60))
    }
}

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
) {
    private val wm get() = WorkManager.getInstance(context)

    suspend fun rescheduleAll() {
        val r = settings.currentReminders()
        val trainingDays = settings.currentProfile()?.trainingDays ?: emptySet()
        ReminderType.entries.forEach { schedule(it, r, trainingDays) }
    }

    fun schedule(type: ReminderType, r: ReminderSettings, trainingDays: Set<Int>) {
        val now = LocalDateTime.now()
        val at: LocalDateTime? = when (type) {
            ReminderType.WORKOUT -> if (r.workoutEnabled && trainingDays.isNotEmpty()) ReminderMath.next(now, r.workoutTime, trainingDays) else null
            ReminderType.MEAL -> if (r.mealsEnabled && r.mealTimes.isNotEmpty()) r.mealTimes.map { ReminderMath.next(now, it) }.minOrNull() else null
            ReminderType.HYDRATION -> if (r.hydrationEnabled) ReminderMath.nextHydration(now, r.hydrationStart, r.hydrationEnd, r.hydrationIntervalMin) else null
            ReminderType.WEIGH_IN -> if (r.weighInEnabled) ReminderMath.next(now, r.weighInTime, setOf(r.weighInDay)) else null
            ReminderType.WEEKLY_SUMMARY -> if (r.weeklySummaryEnabled) ReminderMath.next(now, r.weeklySummaryTime, setOf(r.weeklySummaryDay)) else null
        }
        val name = "reminder_${type.name}"
        if (at == null) { wm.cancelUniqueWork(name); return }
        val delay = java.time.Duration.between(now, at).toMillis().coerceAtLeast(1000)
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("type" to type.name))
            .build()
        wm.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, req)
    }

    fun cancelAll() = ReminderType.entries.forEach { wm.cancelUniqueWork("reminder_${it.name}") }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val type = runCatching { ReminderType.valueOf(inputData.getString("type") ?: "") }.getOrNull() ?: return Result.success()
        val ep = EntryPointAccessors.fromApplication(applicationContext, WorkerEntryPoint::class.java)
        val settings = ep.settings()
        val r = settings.currentReminders()
        val profile = settings.currentProfile()
        val db = ep.database()
        val ctx = applicationContext
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val startOfDay = today.atStartOfDay(zone).toInstant().toEpochMilli()

        when (type) {
            ReminderType.WORKOUT -> {
                val trainedToday = db.workoutDao().recentCompleted(1).firstOrNull()?.let { it.startedAt >= startOfDay } == true
                if (!trainedToday) Channels.post(ctx, 2001, Channels.WORKOUT, "Training day", "Your next session is ready when you are.")
            }
            ReminderType.MEAL -> {
                val logged = db.nutritionDao().observeDay(today.toEpochDay()).first().isNotEmpty()
                Channels.post(ctx, 2002, Channels.NUTRITION, "Log your meals", if (logged) "Add anything you've eaten since your last entry." else "A quick log keeps your calorie and protein targets on track.")
            }
            ReminderType.HYDRATION -> Channels.post(ctx, 2003, Channels.NUTRITION, "Water check", "Have a glass of water and tap +250 ml in Repwise.")
            ReminderType.WEIGH_IN -> Channels.post(ctx, 2004, Channels.PROGRESS, "Weekly weigh-in", "Weigh yourself after waking. The trend matters more than any single number.")
            ReminderType.WEEKLY_SUMMARY -> {
                val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay(zone).toInstant().toEpochMilli()
                val done = db.workoutDao().recentCompleted(14).count { it.startedAt >= weekStart }
                val target = profile?.daysPerWeek ?: 3
                Channels.post(ctx, 2005, Channels.PROGRESS, "Your week", "You trained $done of $target planned sessions this week. Open Repwise for your full summary.")
            }
        }
        // Chain the next occurrence.
        ReminderScheduler(ctx, settings).schedule(type, r, profile?.trainingDays ?: emptySet())
        return Result.success()
    }
}
