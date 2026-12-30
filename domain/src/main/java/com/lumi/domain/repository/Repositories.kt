package com.lumi.domain.repository

import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.JournalEntry
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.Mood
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.CheckInSchedule
import com.lumi.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface CycleRepository {
    fun observeEntries(): Flow<List<CycleEntry>>
    fun observeSettings(): Flow<CycleSettings>
    suspend fun addPeriodStart(date: LocalDate)
    suspend fun deleteEntry(id: Long)
    suspend fun saveSettings(settings: CycleSettings)
}

interface CheckInRepository {
    fun observeToday(date: LocalDate): Flow<CheckIn?>
    fun observeRecent(limit: Int): Flow<List<CheckIn>>
    suspend fun save(mood: Mood, note: String?)
}

interface JournalRepository {
    fun observeAll(): Flow<List<JournalEntry>>
    suspend fun add(title: String, body: String): Long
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
    suspend fun completeOnboarding()
}

interface NourishRepository {
    fun library(): List<NourishItem>
    fun suggestion(preferences: UserPreferences, date: LocalDate): NourishItem?
}
