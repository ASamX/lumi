package com.lumi.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CheckInDraft
import com.lumi.domain.model.Language
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import com.lumi.domain.model.SymptomSeverity
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class CheckInUiState(
    val loading: Boolean = true,
    val language: Language = Language.ENGLISH,
    val today: LocalDate = LocalDate.now(),
    val editingDate: LocalDate = LocalDate.now(),
    val mood: Mood? = null,
    val symptoms: Map<Symptom, Int> = emptyMap(),
    val energy: Int? = null,
    val sleep: Int? = null,
    val note: String = "",
    val saved: Boolean = false,
    val recent: List<CheckIn> = emptyList()
) {
    val isToday: Boolean get() = editingDate == today
    val canSave: Boolean get() = mood != null
}

/**
 * The daily check-in: mood, symptoms with how strong they felt, energy, sleep and an optional
 * note. Only the mood is required. An earlier day can be opened and corrected, and saving
 * replaces that day's entry instead of adding a second one.
 */
@HiltViewModel
class CheckInViewModel @Inject constructor(
    private val checkInRepository: CheckInRepository,
    preferencesRepository: PreferencesRepository,
    private val conversation: com.lumi.domain.repository.ConversationRepository,
    private val engine: com.lumi.domain.usecase.LumiConversationEngine
) : ViewModel() {

    private data class Form(
        val mood: Mood? = null,
        val symptoms: Map<Symptom, Int> = emptyMap(),
        val energy: Int? = null,
        val sleep: Int? = null,
        val note: String = ""
    )

    private val editingDate = MutableStateFlow(LocalDate.now())
    private val form = MutableStateFlow(Form())
    private val saved = MutableStateFlow(false)

    val uiState: StateFlow<CheckInUiState> = combine(
        preferencesRepository.observe(),
        form,
        saved,
        checkInRepository.observeRecent(RECENT_LIMIT),
        editingDate
    ) { preferences, current, isSaved, recent, date ->
        CheckInUiState(
            loading = false,
            language = preferences.language,
            today = LocalDate.now(),
            editingDate = date,
            mood = current.mood,
            symptoms = current.symptoms,
            energy = current.energy,
            sleep = current.sleep,
            note = current.note,
            saved = isSaved,
            recent = recent
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckInUiState())

    init {
        load(LocalDate.now())
    }

    /** Opens an earlier day, with whatever she answered that day already filled in. */
    fun edit(date: LocalDate) {
        load(date)
    }

    private fun load(date: LocalDate) {
        editingDate.value = date
        saved.value = false
        viewModelScope.launch {
            val stored = checkInRepository.observeForDate(date).first()
            form.value = if (stored == null) {
                Form()
            } else {
                Form(
                    mood = stored.mood,
                    symptoms = stored.symptoms.associate { it.symptom to it.severity },
                    energy = stored.energy,
                    sleep = stored.sleep,
                    note = stored.note.orEmpty()
                )
            }
        }
    }

    fun setMood(mood: Mood) {
        saved.value = false
        form.update { it.copy(mood = mood) }
    }

    fun toggleSymptom(symptom: Symptom) {
        saved.value = false
        form.update { current ->
            val next = current.symptoms.toMutableMap()
            if (next.containsKey(symptom)) next.remove(symptom) else next[symptom] = DEFAULT_SEVERITY
            current.copy(symptoms = next)
        }
    }

    fun setSeverity(symptom: Symptom, severity: Int) {
        saved.value = false
        form.update {
            it.copy(symptoms = it.symptoms + (symptom to SymptomSeverity.clamp(severity)))
        }
    }

    /** Tapping the chosen level again clears it, so a question can always be left unanswered. */
    fun setEnergy(level: Int) {
        saved.value = false
        form.update { it.copy(energy = if (it.energy == level) null else SymptomSeverity.clamp(level)) }
    }

    fun setSleep(level: Int) {
        saved.value = false
        form.update { it.copy(sleep = if (it.sleep == level) null else SymptomSeverity.clamp(level)) }
    }

    fun setNote(text: String) {
        saved.value = false
        form.update { it.copy(note = text) }
    }

    fun save() {
        val current = form.value
        val mood = current.mood ?: return
        val date = editingDate.value
        viewModelScope.launch {
            checkInRepository.save(
                CheckInDraft(
                    date = date,
                    mood = mood,
                    symptoms = current.symptoms
                        .map { SymptomSeverity(it.key, SymptomSeverity.clamp(it.value)) }
                        .sortedBy { it.symptom.ordinal },
                    energy = current.energy,
                    sleep = current.sleep,
                    note = current.note
                )
            )
            saved.value = true
            // Section 3 of the bank: her answer gets a reply, not silence.
            val reply = engine.replyAfterCheckIn(
                moodId = mood.id,
                addedSymptoms = current.symptoms.isNotEmpty()
            )
            conversation.add(true, reply.text(uiState.value.language), reply.state)
        }
    }

    private companion object {
        const val RECENT_LIMIT = 8
        const val DEFAULT_SEVERITY = 3
    }
}
