package com.lumi.data.repository

import com.lumi.data.local.prefs.PreferencesDataSource
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ALLERGIES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.DIETARY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.DISLIKES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.FAVOURITES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.LANGUAGE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.LAST_TAB
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ONBOARDING_COMPLETE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PERSONALITY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.CHECK_IN_SCHEDULE
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.CheckInSchedule
import com.lumi.domain.model.UserPreferences
import com.lumi.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val dataSource: PreferencesDataSource
) : PreferencesRepository {

    override fun observe(): Flow<UserPreferences> = dataSource.data.map { prefs ->
        UserPreferences(
            language = Language.fromCode(prefs[LANGUAGE] ?: java.util.Locale.getDefault().language),
            favouriteIds = prefs[FAVOURITES] ?: emptySet(),
            dislikedIds = prefs[DISLIKES] ?: emptySet(),
            dietary = prefs[DIETARY] ?: emptySet(),
            allergies = prefs[ALLERGIES] ?: "",
            personality = runCatching { LumiPersonality.valueOf(prefs[PERSONALITY] ?: "GENTLE") }
                .getOrDefault(LumiPersonality.GENTLE),
            checkInSchedule = runCatching {
                CheckInSchedule.valueOf(prefs[CHECK_IN_SCHEDULE] ?: "NONE")
            }.getOrDefault(CheckInSchedule.NONE),
            onboardingComplete = prefs[ONBOARDING_COMPLETE] ?: false,
            lastTab = prefs[LAST_TAB]
        )
    }

    override suspend fun setLastTab(route: String) {
        dataSource.edit { it[LAST_TAB] = route }
    }

    override suspend fun setLanguage(language: Language) {
        dataSource.edit { it[LANGUAGE] = language.code }
    }

    override suspend fun setFavourites(ids: Set<String>) {
        dataSource.edit { it[FAVOURITES] = ids }
    }

    override suspend fun setDislikes(ids: Set<String>) {
        dataSource.edit { it[DISLIKES] = ids }
    }

    override suspend fun setDietary(values: Set<String>) {
        dataSource.edit { it[DIETARY] = values }
    }

    override suspend fun setAllergies(text: String) {
        dataSource.edit { it[ALLERGIES] = text }
    }

    override suspend fun setPersonality(personality: LumiPersonality) {
        dataSource.edit { it[PERSONALITY] = personality.name }
    }

    override suspend fun setCheckInSchedule(schedule: CheckInSchedule) {
        dataSource.edit { it[CHECK_IN_SCHEDULE] = schedule.name }
    }

    override suspend fun completeOnboarding() {
        dataSource.edit { it[ONBOARDING_COMPLETE] = true }
    }
}
