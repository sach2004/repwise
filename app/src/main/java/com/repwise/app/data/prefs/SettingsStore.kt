package com.repwise.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.repwise.app.domain.model.UserProfile
import com.repwise.app.domain.nutrition.NutritionOverrides
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class ReminderSettings(
    val workoutEnabled: Boolean = false,
    /** Minutes after midnight. */
    val workoutTime: Int = 17 * 60 + 30,
    val mealsEnabled: Boolean = false,
    val mealTimes: List<Int> = listOf(13 * 60 + 30, 21 * 60),
    val hydrationEnabled: Boolean = false,
    val hydrationStart: Int = 9 * 60,
    val hydrationEnd: Int = 20 * 60,
    val hydrationIntervalMin: Int = 150,
    val weighInEnabled: Boolean = false,
    /** ISO day of week 1..7. */
    val weighInDay: Int = 1,
    val weighInTime: Int = 7 * 60 + 30,
    val weeklySummaryEnabled: Boolean = false,
    val weeklySummaryDay: Int = 7,
    val weeklySummaryTime: Int = 19 * 60,
)

@Serializable
data class AppSettings(
    val restSound: Boolean = true,
    val restVibrate: Boolean = true,
    val keepScreenOn: Boolean = true,
    val programSeed: Long = 1L,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "repwise_settings")

/** JSON-in-DataStore for small typed settings. Health profile data never leaves the device. */
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val kProfile = stringPreferencesKey("profile")
    private val kOverrides = stringPreferencesKey("nutrition_overrides")
    private val kReminders = stringPreferencesKey("reminders")
    private val kApp = stringPreferencesKey("app")

    val profile: Flow<UserProfile?> = context.dataStore.data.map { p ->
        p[kProfile]?.let { runCatching { json.decodeFromString(UserProfile.serializer(), it) }.getOrNull() }
    }
    val overrides: Flow<NutritionOverrides> = context.dataStore.data.map { p ->
        p[kOverrides]?.let { runCatching { json.decodeFromString(NutritionOverrides.serializer(), it) }.getOrNull() } ?: NutritionOverrides()
    }
    val reminders: Flow<ReminderSettings> = context.dataStore.data.map { p ->
        p[kReminders]?.let { runCatching { json.decodeFromString(ReminderSettings.serializer(), it) }.getOrNull() } ?: ReminderSettings()
    }
    val app: Flow<AppSettings> = context.dataStore.data.map { p ->
        p[kApp]?.let { runCatching { json.decodeFromString(AppSettings.serializer(), it) }.getOrNull() } ?: AppSettings()
    }

    suspend fun currentProfile(): UserProfile? = profile.first()
    suspend fun currentReminders(): ReminderSettings = reminders.first()
    suspend fun currentApp(): AppSettings = app.first()

    suspend fun saveProfile(p: UserProfile) = context.dataStore.edit { it[kProfile] = json.encodeToString(UserProfile.serializer(), p) }
    suspend fun saveOverrides(o: NutritionOverrides) = context.dataStore.edit { it[kOverrides] = json.encodeToString(NutritionOverrides.serializer(), o) }
    suspend fun saveReminders(r: ReminderSettings) = context.dataStore.edit { it[kReminders] = json.encodeToString(ReminderSettings.serializer(), r) }
    suspend fun saveApp(a: AppSettings) = context.dataStore.edit { it[kApp] = json.encodeToString(AppSettings.serializer(), a) }

    suspend fun clear() = context.dataStore.edit { it.clear() }

    /** Raw JSON values for backup export. */
    suspend fun exportRaw(): Map<String, String> = context.dataStore.data.first().asMap().mapNotNull { (k, v) -> (v as? String)?.let { k.name to it } }.toMap()

    suspend fun importRaw(values: Map<String, String>) = context.dataStore.edit { prefs ->
        prefs.clear()
        values.forEach { (k, v) -> if (k in setOf("profile", "nutrition_overrides", "reminders", "app")) prefs[stringPreferencesKey(k)] = v }
    }
}
