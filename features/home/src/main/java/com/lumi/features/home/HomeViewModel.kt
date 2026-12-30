package com.lumi.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.model.CycleEstimate
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiMessage
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.Mood
import com.lumi.domain.model.CheckInSchedule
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val language: Language = Language.ENGLISH,
    val estimate: CycleEstimate = CycleEstimate(null, null, com.lumi.domain.model.CyclePhase.UNKNOWN, null, com.lumi.domain.model.EstimateConfidence.NONE, null, null),
    val suggestion: NourishItem? = null,
    val todayMood: Mood? = null,
    val personality: com.lumi.domain.model.LumiPersonality = com.lumi.domain.model.LumiPersonality.GENTLE,
    val lumiState: LumiState = LumiState.IDLE,
    val partOfDay: Int = 0,
    val userName: String? = null,
    val today: LocalDate = LocalDate.now()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val authRepository: com.lumi.domain.auth.AuthRepository,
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
            partOfDay = partOfDay(),
            userName = userName,
            today = LocalDate.now()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private var preferencesSnapshot: UserPreferences = UserPreferences()
    private var userName: String? = null

    init {
        viewModelScope.launch {
            preferencesRepository.observe().collect { preferencesSnapshot = it }
        }
        viewModelScope.launch {
            authRepository.currentUser.collect { user -> userName = user?.displayName }
        }
    }

    fun saveMood(mood: Mood) {
        viewModelScope.launch {
            checkInRepository.save(mood, null)
            _extra.update { it.copy(checkInSaved = true, lumiState = LumiState.COMFORTING) }
            delay(RESPONDING_MS)
            _extra.update { it.copy(lumiState = LumiState.IDLE) }
        }
    }

    fun addLastPeriodStart(date: LocalDate) {
        viewModelScope.launch { cycleRepository.addPeriodStart(date) }
    }

    fun talk(input: String) {
        val reply = talkToLumi(input, preferencesSnapshot.personality, preferencesSnapshot.language)
        _extra.update { it.copy(messages = it.messages + reply, lumiState = reply.state) }
        viewModelScope.launch {
            delay(RESPONDING_MS)
            _extra.update { it.copy(lumiState = LumiState.IDLE) }
        }
    }

    fun greet() {
        viewModelScope.launch {
            _extra.update { it.copy(lumiState = LumiState.GREETING) }
            delay(RESPONDING_MS)
            _extra.update { it.copy(lumiState = LumiState.IDLE) }
        }
    }

    fun signOut() {
        viewModelScope.launch { authRepository.signOut() }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            runCatching { authRepository.deleteAccount() }
                .onFailure { authRepository.signOut() }
        }
    }

    fun refreshToday() {
        _extra.update { it.copy(lumiState = it.lumiState) }
    }

    fun setLumiState(state: LumiState) {
        _extra.update { it.copy(lumiState = state) }
    }

    private companion object {
        const val RESPONDING_MS = 2_200L
    }

    private fun partOfDay(): Int = when (LocalTime.now().hour) {
        in 5..11 -> 0
        in 12..16 -> 1
        else -> 2
    }
}
