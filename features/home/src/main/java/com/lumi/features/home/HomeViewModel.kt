package com.lumi.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.model.CheckInDraft
import com.lumi.domain.model.CycleEstimate
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiMessage
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.Mood
import com.lumi.domain.model.CheckInSchedule
import com.lumi.domain.model.UserPreferences
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.CycleRepository
import com.lumi.domain.repository.PreferencesRepository
import com.lumi.domain.usecase.GetCycleEstimateUseCase
import com.lumi.domain.usecase.TalkToLumiUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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
    val suggestion: com.lumi.domain.model.Recipe? = null,
    val todayMood: Mood? = null,
    val personality: com.lumi.domain.model.LumiPersonality = com.lumi.domain.model.LumiPersonality.GENTLE,
    val lumiState: LumiState = LumiState.IDLE,
    val partOfDay: Int = 0,
    val userName: String? = null,
    val today: LocalDate = LocalDate.now(),
    val photoThumb: String? = null,
    val overlayEnabled: Boolean = false,
    /** Her saved robot look, so the choice shows here and not only on its own screen. */
    val robotColor: String = "default",
    val robotAccessory: String = "none",
    val robotOutfit: String = "none",
    /** How Lumi says good morning: gentle, short, or friendly. */
    val greetingStyle: String = "gentle",
    /** False when the phone has no connection, so the screen can say the records are safe. */
    val online: Boolean = true,
    /**
     * Why this suggestion is on screen, in her own stored settings. Null when nothing she chose
     * drove it, so the card says nothing rather than inventing a reason.
     */
    val suggestionReason: String? = null,
    /** True when the app closed on her and the trace is still on the phone. */
    val crashWaiting: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val authRepository: com.lumi.domain.auth.AuthRepository,
    private val cycleRepository: CycleRepository,
    private val checkInRepository: CheckInRepository,
    getCycleEstimate: GetCycleEstimateUseCase,
    private val nourishRepository: com.lumi.domain.repository.NourishRepository,
    private val crashStore: com.lumi.domain.diagnostics.CrashStore,
    private val talkToLumi: TalkToLumiUseCase,
    private val overlay: com.lumi.domain.overlay.OverlayController,
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context
) : ViewModel() {

    private val online = MutableStateFlow(true)

    init {
        // Watched here rather than in the screen, so the banner is a fact about the phone.
        val context = appContext
        val manager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
            as? android.net.ConnectivityManager
        if (manager != null) {
            val callback = object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    online.value = true
                }

                override fun onLost(network: android.net.Network) {
                    online.value = false
                }
            }
            runCatching {
                manager.registerDefaultNetworkCallback(callback)
                online.value = manager.activeNetwork != null
            }
        }
    }

    private val _extra = MutableStateFlow(Extra())
    val extra: StateFlow<Extra> = _extra.asStateFlow()

    data class Extra(
        val lumiState: LumiState = LumiState.IDLE,
        val messages: List<LumiMessage> = emptyList(),
        val checkInSaved: Boolean = false
    )

    // Five sources are combined here, and the connection is folded in after: combine has no
    // typed overload beyond five, and the untyped one hands back an array, not the values.
    private val baseState: StateFlow<HomeUiState> = combine(
        getCycleEstimate(),
        preferencesRepository.observe(),
        checkInRepository.observeToday(LocalDate.now()),
        _extra,
        overlay.enabled
    ) { estimate, preferences, checkIn, extra, overlayEnabled ->
        HomeUiState(
            online = true,
            robotColor = preferences.robotColor,
            robotAccessory = preferences.robotAccessory,
            robotOutfit = preferences.robotOutfit,
            greetingStyle = preferences.robotGreeting,
            loading = false,
            language = preferences.language,
            estimate = estimate,
            suggestion = suggestionFor(preferences),
            suggestionReason = reasonFor(suggestionFor(preferences), preferences),
            todayMood = checkIn?.mood,
            personality = preferences.personality,
            lumiState = extra.lumiState,
            partOfDay = partOfDay(),
            userName = userName,
            today = LocalDate.now(),
            photoThumb = preferences.photoThumb,
            overlayEnabled = overlayEnabled,
            crashWaiting = crashStore.lastTrace() != null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    val uiState: StateFlow<HomeUiState> = combine(baseState, online) { state, isOnline ->
        state.copy(online = isOnline)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /**
     * One suggestion, from the same engine the shelves use: her declared allergens and her diet
     * decide it, never a substring match on a tag. The old tag-based path stayed on the Home card
     * after the recipe model landed, which meant the screen she opens first was the one screen the
     * allergen work did not reach.
     */
    private fun suggestionFor(prefs: UserPreferences): com.lumi.domain.model.Recipe? =
        com.lumi.domain.model.RecipeSelection.suggestForToday(
            recipes = nourishRepository.recipes(prefs),
            profile = com.lumi.domain.model.AllergyProfile.from(prefs.allergies),
            diets = prefs.dietary.mapNotNull {
                com.lumi.domain.model.Diet.fromId(it) ?: com.lumi.domain.model.Diet.fromText(it)
            }.toSet(),
            disliked = prefs.dislikedIds,
            day = LocalDate.now()
        )

    /**
     * The stored inputs behind the suggestion, in words. It only ever names what she set: her
     * favourites, her dislikes, her diet, her allergies. Nothing is inferred from her behaviour.
     */
    private fun reasonFor(item: com.lumi.domain.model.Recipe?, prefs: UserPreferences): String? {
        if (item == null) return null
        val arabic = prefs.language == Language.ARABIC
        val reasons = mutableListOf<String>()
        if (item.id in prefs.favouriteRecipes) reasons += if (arabic) "من المفضلات اللي اخترتيها" else "one of your favourites"
        if (prefs.dislikedIds.isNotEmpty() && item.id !in prefs.dislikedIds) {
            reasons += if (arabic) "بعيد عن اللي مش بتحبيه" else "away from what you dislike"
        }
        if (prefs.dietary.isNotEmpty()) reasons += if (arabic) "مناسب لطريقة أكلك" else "fits how you eat"
        if (prefs.allergies.isNotBlank()) reasons += if (arabic) "متشيّك على حساسيتك" else "checked against your allergies"
        if (reasons.isEmpty()) return null
        return (if (arabic) "الاقتراح ده جاي من: " else "This is here because: ") + reasons.joinToString(
            if (arabic) "، " else ", "
        )
    }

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
            checkInRepository.save(CheckInDraft(date = LocalDate.now(), mood = mood))
            _extra.update { it.copy(checkInSaved = true, lumiState = LumiState.COMFORTING) }
            delay(RESPONDING_MS)
            _extra.update { it.copy(lumiState = LumiState.IDLE) }
        }
    }

    fun setOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch { overlay.setEnabled(enabled) }
    }

    fun hideOverlayForToday() {
        viewModelScope.launch { overlay.hideForToday() }
    }

    fun setPhoto(base64Jpeg: String?) {
        viewModelScope.launch { preferencesRepository.setPhotoThumb(base64Jpeg) }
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
            // Quiet mode means the robot stops starting things. Anything she taps still answers.
            if (preferencesRepository.observe().first().quietMode) return@launch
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
