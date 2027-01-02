package com.lumi.features.cycle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleEstimate
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.EstimateConfidence
import com.lumi.domain.model.Language
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.CycleRepository
import com.lumi.domain.repository.PreferencesRepository
import com.lumi.domain.usecase.GetCycleEstimateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

private val EMPTY_ESTIMATE = CycleEstimate(
    nextPeriodStart = null,
    daysUntilNext = null,
    phase = CyclePhase.UNKNOWN,
    pmsWindowStart = null,
    confidence = EstimateConfidence.NONE,
    cycleLengthUsed = null,
    lastPeriodStart = null
)

data class CycleUiState(
    val loading: Boolean = true,
    val language: Language = com.lumi.core.common.AppLanguage.current,
    val today: LocalDate = LocalDate.now(),
    val month: YearMonth = YearMonth.now(),
    val entries: List<CycleEntry> = emptyList(),
    val estimate: CycleEstimate = EMPTY_ESTIMATE,
    val periodLength: Int? = null,
    val checkIns: Map<LocalDate, CheckIn> = emptyMap(),
    val selectedDate: LocalDate? = LocalDate.now(),
    val showInsights: Boolean = false
) {
    /** The days she actually recorded. Drawn as filled days. */
    val recordedDays: Set<LocalDate> =
        entries.flatMap { it.recordedDays(periodLength) }.toSet()

    /** The days the estimate points at. Drawn as outlined days, never filled. */
    val predictedDays: Set<LocalDate> = run {
        val start = estimate.nextPeriodStart ?: return@run emptySet()
        val length = (periodLength ?: DEFAULT_PERIOD_LENGTH).coerceIn(1, 15)
        (0 until length).map { start.plusDays(it.toLong()) }.toSet()
    }

    val symptomDays: Set<LocalDate> =
        checkIns.values.filter { it.symptoms.isNotEmpty() }.map { it.date }.toSet()

    fun entryOn(date: LocalDate): CycleEntry? =
        entries.firstOrNull { date in it.recordedDays(periodLength) }

    fun checkInOn(date: LocalDate): CheckIn? = checkIns[date]

    companion object {
        const val DEFAULT_PERIOD_LENGTH = 5
    }
}

/**
 * The Cycle tab: the month calendar (08), the insights (10) and the entry point to the
 * details of one recorded period (09).
 */
@HiltViewModel
class CycleViewModel @Inject constructor(
    private val cycleRepository: CycleRepository,
    checkInRepository: CheckInRepository,
    preferencesRepository: PreferencesRepository,
    getCycleEstimate: GetCycleEstimateUseCase
) : ViewModel() {

    private data class LocalState(
        val month: YearMonth = YearMonth.now(),
        val selected: LocalDate = LocalDate.now(),
        val showInsights: Boolean = false
    )

    private val local = MutableStateFlow(LocalState())

    private val base = combine(
        cycleRepository.observeEntries(),
        cycleRepository.observeSettings(),
        preferencesRepository.observe()
    ) { entries, settings, preferences ->
        Triple(entries, settings, preferences.language)
    }

    val uiState: StateFlow<CycleUiState> = combine(
        getCycleEstimate(),
        base,
        checkInRepository.observeAll(),
        local
    ) { estimate, (entries, settings, language), checkIns, localState ->
        CycleUiState(
            loading = false,
            language = language,
            today = LocalDate.now(),
            month = localState.month,
            entries = entries,
            estimate = estimate,
            periodLength = settings.periodLength,
            checkIns = checkIns.associateBy { it.date },
            selectedDate = localState.selected,
            showInsights = localState.showInsights
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CycleUiState())

    fun previousMonth() {
        local.update { it.copy(month = it.month.minusMonths(1)) }
    }

    fun nextMonth() {
        local.update { it.copy(month = it.month.plusMonths(1)) }
    }

    fun select(date: LocalDate) {
        local.update { it.copy(selected = date) }
    }

    fun showInsights(show: Boolean) {
        local.update { it.copy(showInsights = show) }
    }

    fun logPeriodStart(date: LocalDate) {
        viewModelScope.launch { cycleRepository.addPeriodStart(date) }
    }
}
