package com.lumi.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.model.CycleEstimate
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiMessage
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.Mood
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.UserPreferences
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.CycleRepository
import com.lumi.domain.repository.PreferencesRepository
import com.lumi.domain.usecase.GetCycleEstimateUseCase
import com.lumi.domain.usecase.GetSuggestionUseCase
import com.lumi.domain.usecase.TalkToLumiUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val language: Language = Language.ENGLISH,
    val estimate: CycleEstimate = CycleEstimate(null, null, com.lumi.domain.model.CyclePhase.UNKNOWN, null, com.lumi.domain.model.EstimateConfidence.NONE, 28, null),
    val suggestion: NourishItem? = null,
    val todayMood: Mood? = null,
    val personality: com.lumi.domain.model.LumiPersonality = com.lumi.domain.model.LumiPersonality.GENTLE,
    val lumiState: LumiState = LumiState.IDLE,
    val partOfDay: Int = 0
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val cycleRepository: CycleRepository,
    private val checkInRepository: CheckInRepository,
    getCycleEstimate: GetCycleEstimateUseCase,
    private val getSuggestion: GetSuggestionUseCase,
    private val talkToLumi: TalkToLumiUseCase
) : ViewModel() {

    private val _extra = MutableStateFlow(Extra())
    val extra: StateFlow<Extra> = _extra.asStateFlow()

    data class Extra(
        val lumiState: LumiState = LumiState.IDLE,
        val messages: List<LumiMessage> = emptyList(),
        val checkInSaved: Boolean = false
    )

    val uiState: StateFlow<HomeUiState> = combine(
        getCycleEstimate(),
        preferencesRepository.observe(),
        checkInRepository.observeToday(LocalDate.now()),
        _extra
    ) { estimate, preferences, checkIn, extra ->
        HomeUiState(
            loading = false,
            language = preferences.language,
            estimate = estimate,
            suggestion = getSuggestion(preferences, LocalDate.now()),
            todayMood = checkIn?.mood,
            personality = preferences.personality,
            lumiState = extra.lumiState,
            partOfDay = partOfDay()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private var preferencesSnapshot: UserPreferences = UserPreferences()

    init {
        viewModelScope.launch {
            preferencesRepository.observe().collect { preferencesSnapshot = it }
        }
    }

    fun saveMood(mood: Mood) {
        viewModelScope.launch {
            checkInRepository.save(mood, null)
            _extra.update { it.copy(checkInSaved = true, lumiState = LumiState.COMFORTING) }
        }
    }

    fun addLastPeriodStart(date: LocalDate) {
        viewModelScope.launch { cycleRepository.addPeriodStart(date) }
    }

    fun talk(input: String) {
        val reply = talkToLumi(input, preferencesSnapshot.personality, preferencesSnapshot.language)
        _extra.update { it.copy(messages = it.messages + reply, lumiState = reply.state) }
    }

    fun setLumiState(state: LumiState) {
        _extra.update { it.copy(lumiState = state) }
    }

    private fun partOfDay(): Int = when (LocalTime.now().hour) {
        in 5..11 -> 0
        in 12..16 -> 1
        else -> 2
    }
}
