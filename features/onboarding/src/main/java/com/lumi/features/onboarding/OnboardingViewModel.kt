package com.lumi.features.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.Regularity
import com.lumi.domain.model.TalkPreference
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
    val cycleLength: Int = 28,
    val periodLength: Int = 5,
    val regularity: Regularity = Regularity.UNSURE,
    val library: List<NourishItem> = emptyList(),
    val favourites: Set<String> = emptySet(),
    val dislikes: Set<String> = emptySet(),
    val dietary: Set<String> = emptySet(),
    val allergies: String = "",
    val personality: LumiPersonality = LumiPersonality.GENTLE,
    val talkPreference: TalkPreference = TalkPreference.ONLY_WHEN_OPENED
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val cycleRepository: CycleRepository,
    nourishRepository: NourishRepository
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState(library = nourishRepository.library()))
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.observe().first()
            val settings = cycleRepository.observeSettings().first()
            _state.update {
                it.copy(
                    language = prefs.language,
                    favourites = prefs.favouriteIds,
                    dislikes = prefs.dislikedIds,
                    dietary = prefs.dietary,
                    allergies = prefs.allergies,
                    personality = prefs.personality,
                    talkPreference = prefs.talkPreference,
                    lastPeriodStart = settings.lastPeriodStart,
                    cycleLength = settings.averageCycleLength,
                    periodLength = settings.periodLength,
                    regularity = settings.regularity
                )
            }
        }
    }

    fun next() = _state.update { it.copy(step = (it.step + 1).coerceAtMost(3)) }

    fun back() = _state.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }

    fun setLanguage(language: Language) {
        _state.update { it.copy(language = language) }
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun setLastPeriod(date: LocalDate) = _state.update { it.copy(lastPeriodStart = date) }

    fun setCycleLength(value: Int) = _state.update { it.copy(cycleLength = value.coerceIn(18, 60)) }

    fun setPeriodLength(value: Int) = _state.update { it.copy(periodLength = value.coerceIn(1, 12)) }

    fun setRegularity(value: Regularity) = _state.update { it.copy(regularity = value) }

    fun toggleFavourite(id: String) = _state.update {
        it.copy(favourites = if (id in it.favourites) it.favourites - id else it.favourites + id)
    }

    fun toggleDislike(id: String) = _state.update {
        it.copy(dislikes = if (id in it.dislikes) it.dislikes - id else it.dislikes + id)
    }

    fun toggleDietary(key: String) = _state.update {
        it.copy(dietary = if (key in it.dietary) it.dietary - key else it.dietary + key)
    }

    fun setAllergies(text: String) = _state.update { it.copy(allergies = text) }

    fun setPersonality(value: LumiPersonality) = _state.update { it.copy(personality = value) }

    fun setTalkPreference(value: TalkPreference) = _state.update { it.copy(talkPreference = value) }

    fun finish() {
        val current = _state.value
        viewModelScope.launch {
            preferencesRepository.setFavourites(current.favourites)
            preferencesRepository.setDislikes(current.dislikes)
            preferencesRepository.setDietary(current.dietary)
            preferencesRepository.setAllergies(current.allergies)
            preferencesRepository.setPersonality(current.personality)
            preferencesRepository.setTalkPreference(current.talkPreference)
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
