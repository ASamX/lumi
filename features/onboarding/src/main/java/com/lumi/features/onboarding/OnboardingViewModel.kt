package com.lumi.features.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.model.CheckInSchedule
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.Regularity
import com.lumi.domain.repository.CycleRepository
import com.lumi.domain.repository.NourishRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class OnboardingState(
    val step: Int = 0,
    val language: Language = Language.ENGLISH,
    val lastPeriodStart: LocalDate? = null,
    /** Null means she has not told us, and the app must not assume 28. */
    val cycleLength: Int? = null,
    /** Null means she has not told us. */
    val periodLength: Int? = null,
    val regularity: Regularity = Regularity.UNSURE,
    val library: List<NourishItem> = emptyList(),
    val favourites: Set<String> = emptySet(),
    val dislikes: Set<String> = emptySet(),
    val dietary: Set<String> = emptySet(),
    val allergies: String = "",
    val personality: LumiPersonality = LumiPersonality.GENTLE,
    val schedule: CheckInSchedule = CheckInSchedule.NONE
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val cycleRepository: CycleRepository,
    nourishRepository: NourishRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        OnboardingState(
            library = nourishRepository.library(),
            step = com.lumi.core.common.screenshot.ScreenshotOverrides.onboardingStep ?: 0,
            language = com.lumi.core.common.screenshot.ScreenshotOverrides.language ?: Language.ENGLISH
        )
    )
    val state = _state.asStateFlow()

    private var loaded = false

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.observe().first()
            val settings = cycleRepository.observeSettings().first()
            // Only fill the form from storage until she starts changing it.
            if (loaded) return@launch
            _state.update {
                it.copy(
                    language = prefs.language,
                    favourites = prefs.favouriteIds,
                    dislikes = prefs.dislikedIds,
                    dietary = prefs.dietary,
                    allergies = prefs.allergies,
                    personality = prefs.personality,
                    schedule = prefs.checkInSchedule,
                    lastPeriodStart = settings.lastPeriodStart,
                    cycleLength = settings.averageCycleLength,
                    periodLength = settings.periodLength,
                    regularity = settings.regularity
                )
            }
        }
    }

    fun next() {
        loaded = true
        _state.update { it.copy(step = (it.step + 1).coerceAtMost(3)) }
    }

    fun back() {
        loaded = true
        _state.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }
    }

    fun setLanguage(language: Language) {
        loaded = true
        _state.update { it.copy(language = language) }
    }

    fun setLastPeriod(date: LocalDate) {
        loaded = true
        if (date.isAfter(LocalDate.now())) return
        _state.update { it.copy(lastPeriodStart = date) }
    }

    fun setCycleLength(value: Int?) {
        loaded = true
        _state.update { it.copy(cycleLength = value?.coerceIn(18, 60)) }
    }

    fun setPeriodLength(value: Int?) {
        loaded = true
        _state.update { it.copy(periodLength = value?.coerceIn(1, 12)) }
    }

    fun setRegularity(value: Regularity) {
        loaded = true
        _state.update { it.copy(regularity = value) }
    }

    fun skipCycleDetails() {
        loaded = true
        _state.update { it.copy(cycleLength = null, periodLength = null, step = (it.step + 1).coerceAtMost(3)) }
    }

    fun toggleFavourite(id: String) {
        loaded = true
        _state.update {
            it.copy(
                favourites = if (id in it.favourites) it.favourites - id else it.favourites + id,
                dislikes = it.dislikes - id
            )
        }
    }

    fun toggleDislike(id: String) {
        loaded = true
        _state.update {
            it.copy(
                dislikes = if (id in it.dislikes) it.dislikes - id else it.dislikes + id,
                favourites = it.favourites - id
            )
        }
    }

    fun toggleDietary(key: String) {
        loaded = true
        _state.update {
            it.copy(dietary = if (key in it.dietary) it.dietary - key else it.dietary + key)
        }
    }

    fun setAllergies(text: String) {
        loaded = true
        _state.update { it.copy(allergies = text) }
    }

    fun setPersonality(value: LumiPersonality) {
        loaded = true
        _state.update { it.copy(personality = value) }
    }

    fun setSchedule(value: CheckInSchedule) {
        loaded = true
        _state.update { it.copy(schedule = value) }
    }

    fun finish() {
        loaded = true
        val current = _state.value
        viewModelScope.launch {
            preferencesRepository.setLanguage(current.language)
            preferencesRepository.setFavourites(current.favourites)
            preferencesRepository.setDislikes(current.dislikes)
            preferencesRepository.setDietary(current.dietary)
            preferencesRepository.setAllergies(current.allergies)
            preferencesRepository.setPersonality(current.personality)
            preferencesRepository.setCheckInSchedule(current.schedule)
            cycleRepository.saveSettings(
                CycleSettings(
                    averageCycleLength = current.cycleLength,
                    periodLength = current.periodLength,
                    regularity = current.regularity,
                    lastPeriodStart = current.lastPeriodStart
                )
            )
            current.lastPeriodStart?.let { date ->
                val existing = cycleRepository.observeEntries().first()
                if (existing.none { it.startDate == date }) cycleRepository.addPeriodStart(date)
            }
            preferencesRepository.completeOnboarding()
        }
    }
}
