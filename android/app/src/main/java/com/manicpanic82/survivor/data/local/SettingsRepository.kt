package com.manicpanic82.survivor.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.AppSettings
import com.manicpanic82.survivor.domain.DisasterProfileSettings
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.SettingsMapping
import com.manicpanic82.survivor.domain.SettingsRepositoryPort
import com.manicpanic82.survivor.domain.training.TrainingLogic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "survivor_settings")

class SettingsRepositoryImpl(context: Context) : SettingsRepositoryPort {
    private val store = context.applicationContext.settingsDataStore

    override val settings: Flow<AppSettings> = store.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .mapPrefs()

    override suspend fun update(transform: (AppSettings) -> AppSettings): AppResult<Unit> = try {
        val current = store.data.catch { emit(emptyPreferences()) }.first().toSettings()
        val next = transform(current)
        store.edit { p -> p.write(next) }
        AppResult.Success(Unit)
    } catch (e: IOException) { AppResult.Success(Unit) } // corruption -> defaults, non-fatal
      catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    override suspend fun setDisaster(profile: DisasterProfileSettings): AppResult<Unit> =
        update { it.copy(disaster = profile) }

    override suspend fun setThemeDark(dark: Boolean?): AppResult<Unit> = update { it.copy(themeDark = dark) }
    override suspend fun setOnboardingSeen(): AppResult<Unit> = update { it.copy(onboardingSeen = true) }

    /** Completed lesson ids (DataStore CSV, stage 5 — no Room schema bump). */
    val completedLessons: Flow<Set<String>> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { TrainingLogic.completedFromCsv(it[Keys.LESSONS_COMPLETED]) }

    /** Daily reminder opt-in (default OFF; missing key means off). */
    val remindersEnabled: Flow<Boolean> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it[Keys.REMINDERS_ENABLED] == true }

    suspend fun setLessonCompleted(lessonId: String, completed: Boolean): AppResult<Unit> = try {
        store.edit { p ->
            val current = TrainingLogic.completedFromCsv(p[Keys.LESSONS_COMPLETED]).toMutableSet()
            if (completed) current += lessonId else current -= lessonId
            p[Keys.LESSONS_COMPLETED] = TrainingLogic.toCsv(current)
        }
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    suspend fun setRemindersEnabled(enabled: Boolean): AppResult<Unit> = try {
        store.edit { p -> p[Keys.REMINDERS_ENABLED] = enabled }
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    private fun Flow<Preferences>.mapPrefs(): Flow<AppSettings> = map { it.toSettings() }
    private fun Preferences.toSettings(): AppSettings = SettingsMapping.settings(
        themeDark = this[Keys.THEME_DARK],
        disasterActive = this[Keys.DISASTER_ACTIVE],
        disasterType = this[Keys.DISASTER_TYPE],
        disasterSince = this[Keys.DISASTER_SINCE],
        disasterSinceEpochMs = this[Keys.DISASTER_SINCE_EPOCH],
        allowMetered = this[Keys.ALLOW_METERED],
        storageBudgetMb = this[Keys.STORAGE_BUDGET_MB],
        onboardingSeen = this[Keys.ONBOARDING_SEEN],
    )
    private fun MutablePreferences.write(s: AppSettings) {
        if (s.themeDark == null) remove(Keys.THEME_DARK) else this[Keys.THEME_DARK] = s.themeDark
        this[Keys.DISASTER_ACTIVE] = s.disaster.active
        if (s.disaster.type == null) remove(Keys.DISASTER_TYPE) else this[Keys.DISASTER_TYPE] = s.disaster.type
        if (s.disaster.sinceText == null) remove(Keys.DISASTER_SINCE) else this[Keys.DISASTER_SINCE] = s.disaster.sinceText
        if (s.disaster.sinceEpochMs == null) remove(Keys.DISASTER_SINCE_EPOCH) else this[Keys.DISASTER_SINCE_EPOCH] = s.disaster.sinceEpochMs
        this[Keys.ALLOW_METERED] = s.allowMeteredDownloads
        this[Keys.STORAGE_BUDGET_MB] = s.storageBudgetMb
        this[Keys.ONBOARDING_SEEN] = s.onboardingSeen
    }
    private fun emptyPreferences(): Preferences = androidx.datastore.preferences.core.emptyPreferences()
    private object Keys {
        val THEME_DARK = booleanPreferencesKey("theme_dark")
        val DISASTER_ACTIVE = booleanPreferencesKey("disaster_active")
        val DISASTER_TYPE = stringPreferencesKey("disaster_type")
        val DISASTER_SINCE = stringPreferencesKey("disaster_since_text")
        val DISASTER_SINCE_EPOCH = longPreferencesKey("disaster_since_epoch_ms")
        val ALLOW_METERED = booleanPreferencesKey("allow_metered_downloads")
        val STORAGE_BUDGET_MB = intPreferencesKey("storage_budget_mb")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val LESSONS_COMPLETED = stringPreferencesKey("lessons_completed_csv")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
    }
}
