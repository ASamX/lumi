package com.lumi.domain.repository

import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CheckInDraft
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.JournalEntry
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.Mood
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.Recipe
import com.lumi.domain.model.CheckInSchedule
import com.lumi.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface CycleRepository {
    fun observeEntries(): Flow<List<CycleEntry>>
    fun observeSettings(): Flow<CycleSettings>
    suspend fun addPeriodStart(date: LocalDate)

    /** Flow, spotting, end date and her note for one recorded period. */
    /** Returns false when the change was refused (a start date in the future). */
    suspend fun updateEntry(entry: CycleEntry): Boolean
    suspend fun deleteEntry(id: Long)
    suspend fun saveSettings(settings: CycleSettings)
}

interface CheckInRepository {
    fun observeToday(date: LocalDate): Flow<CheckIn?>
    fun observeForDate(date: LocalDate): Flow<CheckIn?>
    fun observeRecent(limit: Int): Flow<List<CheckIn>>

    /** Every saved check-in, newest first. Used by the insights. */
    fun observeAll(): Flow<List<CheckIn>>

    /** The check-ins inside a date range, oldest first. Used by the calendar markers. */
    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<CheckIn>>
    suspend fun save(draft: CheckInDraft)
}

interface JournalRepository {
    fun observeAll(): Flow<List<JournalEntry>>
    suspend fun add(
        title: String,
        body: String,
        mood: com.lumi.domain.model.Mood? = null,
        tags: List<String> = emptyList(),
        privateNote: String? = null
    ): Long
    suspend fun delete(id: Long)
}

interface PreferencesRepository {
    fun observe(): Flow<UserPreferences>
    suspend fun setLanguage(language: Language)
    suspend fun setFavourites(ids: Set<String>)
    suspend fun setDislikes(ids: Set<String>)
    suspend fun setDietary(values: Set<String>)
    suspend fun setAllergies(text: String)
    suspend fun setPersonality(personality: LumiPersonality)
    suspend fun setCheckInSchedule(schedule: CheckInSchedule)
    suspend fun setLastTab(route: String)
    suspend fun setPhotoThumb(base64Jpeg: String?)
    suspend fun setCheckInsEnabled(enabled: Boolean)
    suspend fun setCheckInSlots(slots: Set<com.lumi.domain.model.CheckInTime>)
    suspend fun setQuietHours(startHour: Int, endHour: Int)
    suspend fun setLockScreenPrivate(private: Boolean)
    suspend fun setAdaptiveCheckIns(enabled: Boolean)
    suspend fun setAiRepliesEnabled(enabled: Boolean)

    /** Whether the search box also looks inside her journal. Off unless she says otherwise. */
    suspend fun setSearchIncludesJournal(enabled: Boolean)

    /** The recent searches she can clear in one tap. Queries only, on the phone only. */
    suspend fun setSearchHistory(queries: List<String>)

    /** The breathing exercise's soft tone. Off unless she turns it on. */
    suspend fun setBreathingSound(enabled: Boolean)

    /** Quiet mode: the robot stops speaking on its own. */
    suspend fun setQuietMode(enabled: Boolean)

    /** Turning this off stops anything new from being copied to her account. */
    suspend fun setBackupEnabled(enabled: Boolean)
    suspend fun setTheme(theme: com.lumi.domain.model.ThemeChoice)
    suspend fun setFavouriteRecipes(ids: Set<String>)
    suspend fun setPantry(ids: Set<String>)
    suspend fun setComfortKit(items: Set<String>)
    suspend fun setRobotLook(
        color: String,
        background: String,
        greeting: String,
        name: String,
        accessory: String = "none",
        outfit: String = "none"
    )
    suspend fun completeOnboarding()

    /** Whether the journal, the memories and the export sit behind a PIN. */
    fun observeAppLock(): Flow<com.lumi.domain.lock.AppLock>

    /** Turns the lock on with a new PIN. The PIN itself is never stored, only its hash. */
    suspend fun enableAppLock(pin: String)

    /** Turns the lock off. Callers check the PIN first; this does not. */
    suspend fun disableAppLock()

    /** True when this PIN opens the lock. The stored hash never leaves the data layer. */
    suspend fun verifyAppLockPin(pin: String): Boolean

    /** The questions she wants to ask at a visit. On this phone, encrypted, never uploaded. */
    fun observeVisitQuestions(): Flow<List<com.lumi.domain.care.VisitQuestion>>
    suspend fun addVisitQuestion(text: String)
    suspend fun setVisitQuestionAsked(id: Long, asked: Boolean)
    suspend fun removeVisitQuestion(id: Long)

    /** What she wrote down after the visit. Also only on this phone. */
    fun observeVisitNotes(): Flow<String>
    suspend fun setVisitNotes(text: String)
}

interface NourishRepository {
    fun library(): List<NourishItem>
    /** Every recipe she is allowed to see, after her allergies and her diet. */
    fun recipes(preferences: UserPreferences): List<Recipe>

    /** One recipe, if it is allowed for her. */
    fun recipe(id: String, preferences: UserPreferences): Recipe?
}
