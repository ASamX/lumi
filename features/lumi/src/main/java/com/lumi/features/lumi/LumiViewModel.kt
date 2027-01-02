package com.lumi.features.lumi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.memory.MemoryCallbacks
import com.lumi.domain.memory.MemoryDraft
import com.lumi.domain.memory.MemorySource
import com.lumi.domain.memory.MemoryStore
import com.lumi.domain.memory.MemoryType
import com.lumi.domain.model.ChatMessage
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.LumiState
import com.lumi.domain.repository.ConversationRepository
import com.lumi.domain.repository.PreferencesRepository
import com.lumi.domain.usecase.GetCycleEstimateUseCase
import com.lumi.domain.usecase.LumiConversationEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

data class LumiUiState(
    val language: Language = Language.ENGLISH,
    /** Her saved robot look, so the chat draws the robot she chose. */
    val robotColor: String = "default",
    val robotAccessory: String = "none",
    val robotOutfit: String = "none",
    val messages: List<ChatMessage> = emptyList(),
    val quickReplies: List<String> = emptyList(),
    val typing: Boolean = false,
    val robotState: LumiState = LumiState.IDLE,
    val phase: CyclePhase = CyclePhase.UNKNOWN,
    val checkInsEnabled: Boolean = true,
    val checkInSlots: Set<com.lumi.domain.model.CheckInTime> =
        setOf(com.lumi.domain.model.CheckInTime.MORNING, com.lumi.domain.model.CheckInTime.EVENING),
    val lockScreenPrivate: Boolean = true,
    val adaptiveCheckIns: Boolean = true,
    val aiRepliesEnabled: Boolean = false,
    /** A card waiting for her tap. Nothing is stored until she taps it. */
    val pendingMemory: MemoryDraft? = null,
    /** The memory list, opened by «انسي ده» and by My account. */
    val memoryListOpen: Boolean = false
)

/** The memory state that is not stored about her: only the card on screen. */
private data class MemoryUi(
    val pending: MemoryDraft? = null,
    val listOpen: Boolean = false
)

@HiltViewModel
class LumiViewModel @Inject constructor(
    private val conversation: ConversationRepository,
    private val preferencesRepository: PreferencesRepository,
    private val scheduling: com.lumi.domain.scheduling.CheckInScheduling,
    getCycleEstimate: GetCycleEstimateUseCase,
    private val engine: LumiConversationEngine,
    private val aiReplies: com.lumi.domain.ai.AiReplyProvider,
    private val memory: MemoryStore
) : ViewModel() {

    private val memoryUi = MutableStateFlow(MemoryUi())
    private var lastCallbackAt: Long? = null
    private var lastCallbackMemoryId: String? = null
    private var callbacksThisConversation = 0

    private val quickReplies = MutableStateFlow<List<String>>(emptyList())
    private val typing = MutableStateFlow(false)
    private val robotState = MutableStateFlow(LumiState.IDLE)
    private var personality = LumiPersonality.GENTLE
    private var language = Language.ENGLISH
    private var phase = CyclePhase.UNKNOWN
    private var lastMoodId: String? = null
    private var aiEnabled = false
    private var quietJob: kotlinx.coroutines.Job? = null
    private var quietAlreadySpoke = false


    private val conversationState: StateFlow<LumiUiState> = combine(
        conversation.observeRecent(80),
        preferencesRepository.observe(),
        getCycleEstimate(),
        quickReplies,
        typing
    ) { messages, preferences, estimate, replies, isTyping ->
        personality = preferences.personality
        language = preferences.language
        aiEnabled = preferences.aiRepliesEnabled
        phase = estimate.phase
        LumiUiState(
            language = preferences.language,
            robotColor = preferences.robotColor,
            robotAccessory = preferences.robotAccessory,
                robotOutfit = preferences.robotOutfit,
            messages = messages,
            quickReplies = replies,
            typing = isTyping,
            robotState = robotState.value,
            phase = estimate.phase,
            checkInsEnabled = preferences.checkInsEnabled,
            checkInSlots = preferences.checkInSlots,
            lockScreenPrivate = preferences.lockScreenPrivate,
            adaptiveCheckIns = preferences.adaptiveCheckIns,
            aiRepliesEnabled = preferences.aiRepliesEnabled
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LumiUiState())

    val uiState: StateFlow<LumiUiState> = combine(conversationState, memoryUi) { state, mem ->
        state.copy(pendingMemory = mem.pending, memoryListOpen = mem.listOpen)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LumiUiState())

    /** Lumi opens the conversation herself the first time the screen is opened today. */
    fun greetIfQuiet() {
        viewModelScope.launch {
            if (conversation.observeRecent(1).first().isNotEmpty()) return@launch
            val opener = engine.checkInMessage(
                time = com.lumi.domain.model.CheckInTime.forHour(LocalTime.now().hour),
                phase = phase,
                alreadyCheckedInToday = false,
                personality = personality
            )
            typing.value = true
            robotState.value = LumiState.THINKING
            delay(600)
            typing.value = false
            conversation.add(true, opener.text(language), opener.state)
            quickReplies.value = opener.quickReplies(language)
            robotState.value = opener.state
        }
    }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        // «انسي ده» opens the list; it never guesses which memory she meant.
        if (isForgetCommand(trimmed)) {
            memoryUi.update { it.copy(listOpen = true) }
            return
        }
        // «افتكري ده» is her asking, so it produces a card with her own words on it.
        if (isRememberCommand(trimmed)) {
            viewModelScope.launch { offerRemember() }
            return
        }
        viewModelScope.launch {
            conversation.add(false, trimmed)
            // She is here, so the silence is over and the quiet watch starts again.
            quietAlreadySpoke = false
            quietJob?.cancel()
            quickReplies.value = emptyList()
            typing.value = true
            robotState.value = LumiState.THINKING
            delay(700)
            // With AI switched on, try it first; anything other than a real answer falls back
            // to Lumi's own written reply, so the conversation never stalls.
            // Arabic AI replies are not good enough yet, so Arabic stays on Lumi's own words.
            // A crisis, a red flag or a medical question never reaches the AI service: it is
            // routed by Lumi's own words below.
            val safetyRoute = com.lumi.domain.safety.SafetyScreen.route(trimmed)
            val aiText = if (com.lumi.domain.ai.AiRouting.useAi(aiEnabled, language, safetyRoute)) {
                aiReplies.reply(trimmed, language, personality, phase)
            } else null
            val reply = engine.reply(
                input = trimmed,
                personality = personality,
                language = language,
                phase = phase,
                lastMoodId = lastMoodId,
                hour = LocalTime.now().hour,
                country = java.util.Locale.getDefault().country,
                // Her last few replies, so neither the words nor the move come back too soon.
                recentReplies = uiState.value.messages.filter { it.fromLumi }.map { it.text }.takeLast(6)
            )
            typing.value = false
            val callback = if (aiText == null) memoryCallback(trimmed, safetyRoute != null) else null
            val callbackText = callback?.let { if (language == Language.ARABIC) it.textAr else it.textEn }
            val text = aiText ?: callbackText ?: reply.text(language)
            conversation.add(true, text, reply.state)
            quickReplies.value = if (aiText != null || callback != null) emptyList() else reply.quickReplies(language)
            robotState.value = reply.state
            startQuietWatch(trimmed)
        }
    }

    /** One callback at most per conversation and per day, and never while she is in distress. */
    private suspend fun memoryCallback(input: String, safetyRoute: Boolean): MemoryCallbacks.Callback? {
        val now = System.currentTimeMillis()
        val today = java.time.LocalDate.now()
        val lastWasToday = lastCallbackAt?.let {
            java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == today
        } ?: false
        val chosen = MemoryCallbacks.choose(
            memories = memory.all(),
            context = MemoryCallbacks.Context(
                now = now,
                safetyRoute = safetyRoute,
                acuteDistress = engine.momentOf(input) in DISTRESS_MOMENTS,
                raisedCategory = raisedCategory(input),
                conversationOpening = false,
                callbacksThisConversation = callbacksThisConversation,
                callbacksToday = if (lastWasToday) 1 else 0,
                lastCallbackMemoryId = lastCallbackMemoryId,
                forgottenIds = emptySet()
            )
        )
        if (chosen != null) {
            lastCallbackAt = now
            lastCallbackMemoryId = chosen.memoryId
            callbacksThisConversation += 1
        }
        return chosen
    }

    /** What she just raised, so a memory only speaks in its own lane. */
    private fun raisedCategory(input: String): MemoryType? {
        val foodWords = listOf("أكل", "أكلتي", "عايزة آكل", "جعانة", "زنجبيل", "شاي", "قهوة", "فطار", "غدا", "عشا", "food", "eat", "hungry", "tea", "coffee")
        return if (foodWords.any { input.contains(it, ignoreCase = true) }) MemoryType.FOOD_PREFERENCE else null
    }

    private fun isForgetCommand(input: String): Boolean =
        FORGET_PHRASES.any { input.contains(it, ignoreCase = true) }

    private fun isRememberCommand(input: String): Boolean =
        REMEMBER_PHRASES.any { input.contains(it, ignoreCase = true) }

    /** Her own words, on a card, waiting for a tap. Dismissing stores nothing. */
    private suspend fun offerRemember() {
        val last = conversation.observeRecent(6).first().lastOrNull { !it.fromLumi } ?: return
        val words = last.text.trim()
        if (words.isEmpty()) return
        memoryUi.update {
            it.copy(
                pending = MemoryDraft(
                    id = "PINNED:" + words.hashCode(),
                    type = MemoryType.PINNED_FACT,
                    label = words,
                    source = MemorySource.PINNED_BY_HER
                )
            )
        }
    }

    fun keepMemory() {
        val draft = memoryUi.value.pending ?: return
        memoryUi.update { it.copy(pending = null) }
        viewModelScope.launch {
            memory.confirm(draft, System.currentTimeMillis())
            conversation.add(
                true,
                if (language == Language.ARABIC) "حفظتها. هتلاقيها في اللي لومي فاكراه." else "Saved. You'll find it in what Lumi remembers.",
                LumiState.COMFORTING
            )
        }
    }

    fun dismissMemory() {
        // A dismiss stores nothing, and Lumi does not ask again.
        memoryUi.update { it.copy(pending = null) }
    }

    fun openMemoryList() {
        memoryUi.update { it.copy(listOpen = true) }
    }

    fun closeMemoryList() {
        memoryUi.update { it.copy(listOpen = false) }
    }

    fun forgetMemory(id: String) {
        viewModelScope.launch {
            memory.forget(id, System.currentTimeMillis())
            memoryUi.update { it.copy(listOpen = false) }
            conversation.add(
                true,
                if (language == Language.ARABIC) "تمام، نسيته." else "Done, forgotten.",
                LumiState.COMFORTING
            )
        }
    }

    fun setCheckInsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCheckInsEnabled(enabled)
            scheduling.reschedule(uiState.value.checkInSlots.takeIf { enabled } ?: emptySet())
        }
    }

    fun toggleSlot(slot: com.lumi.domain.model.CheckInTime) {
        viewModelScope.launch {
            val current = uiState.value.checkInSlots
            val next = if (slot in current) current - slot else current + slot
            preferencesRepository.setCheckInSlots(next)
            scheduling.reschedule(next.takeIf { uiState.value.checkInsEnabled } ?: emptySet())
        }
    }

    fun setLockScreenPrivate(value: Boolean) {
        viewModelScope.launch { preferencesRepository.setLockScreenPrivate(value) }
    }

    fun setAdaptive(value: Boolean) {
        viewModelScope.launch { preferencesRepository.setAdaptiveCheckIns(value) }
    }

    fun setAiReplies(value: Boolean) {
        viewModelScope.launch { preferencesRepository.setAiRepliesEnabled(value) }
    }

    /**
     * Section 4 of the bank: Lumi speaks first after a real silence.
     *
     * Once, not on a loop: after she has spoken she stays quiet until the user says something
     * new. Never inside quiet hours. And it is a line from the bank, chosen by the same picker
     * that will not repeat what she said last.
     */
    private fun startQuietWatch(lastUserText: String) {
        quietJob?.cancel()
        if (quietAlreadySpoke) return
        quietJob = viewModelScope.launch {
            delay(QUIET_MINUTES * 60_000L)
            if (quietAlreadySpoke) return@launch
            val preferences = preferencesRepository.observe().first()
            val hour = LocalTime.now().hour
            if (isQuietHour(hour, preferences.quietStartHour, preferences.quietEndHour)) return@launch
            quietAlreadySpoke = true
            val sad = engine.momentOf(lastUserText) in SAD_MOMENTS
            val reply = engine.speaksFirstAfterQuiet(
                previousAnswerWasSad = sad,
                lastReply = uiState.value.messages.lastOrNull { it.fromLumi }?.text
            )
            robotState.value = reply.state
            conversation.add(true, reply.text(language), reply.state)
        }
    }

    private fun isQuietHour(hour: Int, start: Int, end: Int): Boolean =
        if (start <= end) hour >= start && hour < end else hour >= start || hour < end

    fun clear() {
        viewModelScope.launch {
            conversation.clear()
            quickReplies.value = emptyList()
        }
    }

    private companion object {
        /** A real silence, not a pause: long enough that she is not just thinking. */
        const val QUIET_MINUTES = 12L

        /** «انسي ده» and «افتكري ده», the two memory commands she can type. */
        val FORGET_PHRASES = listOf("انسي ده", "انسى ده", "امسحي ده", "امسحيه", "forget that", "forget this", "delete that")
        val REMEMBER_PHRASES = listOf("افتكري ده", "افتكرى ده", "افتكري كده", "remember this", "remember that")
        val DISTRESS_MOMENTS = setOf(
            com.lumi.domain.usecase.ReplyMoment.SAD,
            com.lumi.domain.usecase.ReplyMoment.ANXIETY,
            com.lumi.domain.usecase.ReplyMoment.OVERWHELMED,
            com.lumi.domain.usecase.ReplyMoment.PAIN_WORRY
        )
        val SAD_MOMENTS = setOf(
            com.lumi.domain.usecase.ReplyMoment.SAD,
            com.lumi.domain.usecase.ReplyMoment.ANXIETY,
            com.lumi.domain.usecase.ReplyMoment.LONELINESS,
            com.lumi.domain.usecase.ReplyMoment.ANGER,
            com.lumi.domain.usecase.ReplyMoment.PAIN_WORRY
        )
    }

}
