package com.lumi.features.cycle

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.FlowLevel
import com.lumi.domain.model.Language
import com.lumi.domain.repository.CycleRepository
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

data class PeriodDetailsUiState(
    val loading: Boolean = true,
    val language: Language = com.lumi.core.common.AppLanguage.current,
    val entry: CycleEntry? = null,
    val saved: Boolean = false,
    /** True when the change was refused, so the screen can say why instead of redrawing. */
    val refusedFutureStart: Boolean = false
)

/**
 * Screen 09 — the details of one recorded period.
 *
 * She can correct the start date herself, and that correction is saved; what the blueprint forbids
 * is a recalculation quietly rewriting what she recorded, and that path never comes through here.
 * A start date in the future is refused and said out loud rather than silently replaced, because a
 * red field with no explanation is its own kind of silent failure.
 */
@HiltViewModel
class PeriodDetailsViewModel @Inject constructor(
    private val cycleRepository: CycleRepository,
    preferencesRepository: PreferencesRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val entryId: Long = savedStateHandle.get<String>("entryId")?.toLongOrNull() ?: 0L

    private val draft = MutableStateFlow<CycleEntry?>(null)
    private val saved = MutableStateFlow(false)
    private val refused = MutableStateFlow(false)

    val uiState: StateFlow<PeriodDetailsUiState> = combine(
        cycleRepository.observeEntries(),
        preferencesRepository.observe(),
        draft,
        combine(saved, refused) { isSaved, isRefused -> isSaved to isRefused }
    ) { entries, preferences, draftEntry, flags ->
        val stored = entries.firstOrNull { it.id == entryId }
        PeriodDetailsUiState(
            loading = stored == null && draftEntry == null,
            language = preferences.language,
            entry = draftEntry ?: stored,
            saved = flags.first,
            refusedFutureStart = flags.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PeriodDetailsUiState())

    init {
        viewModelScope.launch {
            // The form starts from what she recorded, so an edit changes only what she touches.
            cycleRepository.observeEntries().first()
                .firstOrNull { it.id == entryId }
                ?.let { stored -> draft.value = stored }
        }
    }

    fun setStartDate(date: LocalDate) {
        saved.value = false
        refused.value = false
        draft.update { current -> current?.copy(startDate = date) }
    }

    fun setEndDate(date: LocalDate?) {
        saved.value = false
        draft.update { current ->
            current?.copy(endDate = date) ?: current
        }
    }

    fun setFlow(flow: FlowLevel?) {
        saved.value = false
        draft.update { current ->
            if (current == null) current else current.copy(flow = if (current.flow == flow) null else flow)
        }
    }

    fun setSpotting(spotting: Boolean) {
        saved.value = false
        draft.update { current -> current?.copy(spotting = spotting) }
    }

    fun setNotes(notes: String) {
        saved.value = false
        draft.update { current -> current?.copy(notes = notes) }
    }

    fun save(onSaved: () -> Unit) {
        val entry = uiState.value.entry ?: return
        viewModelScope.launch {
            val accepted = cycleRepository.updateEntry(entry)
            if (!accepted) {
                refused.value = true
                return@launch
            }
            saved.value = true
            // The form is rebuilt from what is stored now, so what she sees is what was saved.
            cycleRepository.observeEntries().first()
                .firstOrNull { it.id == entryId }
                ?.let { stored -> draft.value = stored }
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            cycleRepository.deleteEntry(entryId)
            onDeleted()
        }
    }
}
