package com.lumi.features.cycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.core.common.LumiDates
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.core.designsystem.theme.LumiPalette
import com.lumi.core.designsystem.text.LumiStrings
import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.FlowLevel
import com.lumi.domain.model.Language
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Screens 08 (cycle calendar) and 10 (cycle insights), in the Cycle tab, plus the way in to
 * screen 09 for one recorded period.
 *
 * The calendar never mixes the two kinds of day: what she recorded is drawn filled, what the
 * estimate points at is only outlined, and a day with nothing recorded stays empty.
 */
@Composable
fun CycleScreen(
    onOpenPeriod: (Long) -> Unit = {},
    viewModel: CycleViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CycleBody(
        state = state,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onSelect = viewModel::select,
        onShowInsights = viewModel::showInsights,
        onLogPeriodStart = viewModel::logPeriodStart,
        onOpenPeriod = onOpenPeriod
    )
}

/** The calendar tab with fixed state, for the rendered previews. */
@Composable
fun CycleCalendarPreview(state: CycleUiState) {
    CycleBody(state, {}, {}, {}, {}, {}, {})
}

/** The insights tab with fixed state, for the rendered previews. */
@Composable
fun CycleInsightsPreview(state: CycleUiState) {
    CycleBody(state.copy(showInsights = true), {}, {}, {}, {}, {}, {})
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CycleBody(
    state: CycleUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onShowInsights: (Boolean) -> Unit,
    onLogPeriodStart: (LocalDate) -> Unit,
    onOpenPeriod: (Long) -> Unit
) {
    val strings = LocalLumiStrings.current
    val locale = if (state.language == Language.ARABIC) Locale("ar") else Locale.ENGLISH

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text(text = strings.tabCycle, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectChip(
                text = strings.cycleCalendarTab,
                selected = !state.showInsights,
                onClick = { onShowInsights(false) }
            )
            SelectChip(
                text = strings.cycleInsightsTab,
                selected = state.showInsights,
                onClick = { onShowInsights(true) }
            )
        }
        Spacer(Modifier.height(14.dp))

        if (state.showInsights) {
            InsightsBody(state = state, strings = strings, locale = locale)
        } else {
            CalendarBody(
                state = state,
                strings = strings,
                locale = locale,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onSelect = onSelect,
                onLogPeriodStart = onLogPeriodStart,
                onOpenPeriod = onOpenPeriod
            )
        }
        Spacer(Modifier.height(28.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarBody(
    state: CycleUiState,
    strings: LumiStrings,
    locale: Locale,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onLogPeriodStart: (LocalDate) -> Unit,
    onOpenPeriod: (Long) -> Unit
) {
    val month = state.month

    LumiCard {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = strings.calendarPrevMonth
                    )
                }
                Text(
                    text = LumiDates.digits(
                        month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                        locale
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = strings.calendarNextMonth
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            MonthGrid(
                state = state,
                locale = locale,
                onSelect = onSelect
            )
            Spacer(Modifier.height(12.dp))
            Legend(strings = strings)
        }
    }

    Spacer(Modifier.height(12.dp))
    SelectedDayCard(
        state = state,
        strings = strings,
        locale = locale,
        onLogPeriodStart = onLogPeriodStart,
        onOpenPeriod = onOpenPeriod
    )
}

@Composable
private fun MonthGrid(
    state: CycleUiState,
    locale: Locale,
    onSelect: (LocalDate) -> Unit
) {
    val month: YearMonth = state.month
    val firstDayOfWeek: DayOfWeek = WeekFields.of(locale).firstDayOfWeek
    val offset = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val totalDays = month.lengthOfMonth()
    val rows = ((offset + totalDays) + 6) / 7

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            (0..6).forEach { index ->
                val day = firstDayOfWeek.plus(index.toLong())
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = day.getDisplayName(TextStyle.NARROW, locale),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        (0 until rows).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                (0..6).forEach { column ->
                    val index = row * 7 + column
                    val dayNumber = index - offset + 1
                    Box(modifier = Modifier.weight(1f)) {
                        if (dayNumber in 1..totalDays) {
                            val date = month.atDay(dayNumber)
                            DayCell(
                                date = date,
                                state = state,
                                locale = locale,
                                onClick = { onSelect(date) }
                            )
                        } else {
                            Spacer(Modifier.aspectRatio(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    state: CycleUiState,
    locale: Locale,
    onClick: () -> Unit
) {
    val isRecorded = date in state.recordedDays
    val isPredicted = !isRecorded && date in state.predictedDays
    val hasSymptoms = date in state.symptomDays
    val isSelected = state.selectedDate == date
    val isToday = date == state.today

    // A recorded day is a filled blush day. A predicted day is the same colour as an outline
    // only, so the two can never be confused at a glance.
    val fill = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isRecorded -> LumiPalette.Blush
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isRecorded -> LumiPalette.Ink
        isPredicted -> LumiPalette.BlushDeep
        else -> MaterialTheme.colorScheme.onSurface
    }
    val stroke = when {
        isSelected -> BorderStroke(0.dp, Color.Transparent)
        isRecorded -> BorderStroke(1.dp, LumiPalette.BlushDeep)
        isPredicted -> BorderStroke(1.dp, LumiPalette.BlushDeep.copy(alpha = 0.55f))
        isToday -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        else -> BorderStroke(0.dp, Color.Transparent)
    }

    Box(
        modifier = Modifier
            .padding(2.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(fill)
            .border(stroke, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = LumiDates.digits(date.dayOfMonth.toString(), locale),
                style = MaterialTheme.typography.labelMedium,
                color = textColor
            )
            if (hasSymptoms) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(strings: LumiStrings) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LegendItem(
            label = strings.calendarRecordedLegend,
            fill = LumiPalette.Blush,
            borderColor = LumiPalette.BlushDeep
        )
        LegendItem(
            label = strings.calendarPredictedLegend,
            fill = Color.Transparent,
            borderColor = LumiPalette.BlushDeep.copy(alpha = 0.55f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = strings.calendarSymptomsLegend,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendItem(label: String, fill: Color, borderColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(fill)
                .border(BorderStroke(1.dp, borderColor), CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedDayCard(
    state: CycleUiState,
    strings: LumiStrings,
    locale: Locale,
    onLogPeriodStart: (LocalDate) -> Unit,
    onOpenPeriod: (Long) -> Unit
) {
    val date = state.selectedDate
    LumiCard {
        Column {
            Text(
                text = date?.let { LumiDates.formatMonthDay(it, locale) } ?: strings.calendarThisDay,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            if (date == null) {
                Text(
                    text = strings.calendarNothingThisDay,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }
            val entry = state.entryOn(date)
            val checkIn = state.checkInOn(date)
            if (entry == null && checkIn == null) {
                Text(
                    text = strings.calendarNothingThisDay,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (entry != null) {
                PeriodSummary(entry = entry, strings = strings, locale = locale)
                Spacer(Modifier.height(8.dp))
                LumiSecondaryButton(
                    text = strings.calendarEditPeriod,
                    onClick = { onOpenPeriod(entry.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (checkIn != null) {
                if (entry != null) Spacer(Modifier.height(12.dp))
                CheckInSummary(checkIn = checkIn, strings = strings)
            }
            if (entry == null) {
                Spacer(Modifier.height(6.dp))
                LumiTextButton(
                    text = strings.calendarLogStart,
                    onClick = { onLogPeriodStart(date) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PeriodSummary(entry: CycleEntry, strings: LumiStrings, locale: Locale) {
    Column {
        Text(
            text = "${strings.periodStartLabel}: " + LumiDates.formatShort(entry.startDate, locale),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "${strings.periodEndLabel}: " + (
                entry.endDate?.let { LumiDates.formatShort(it, locale) } ?: strings.calendarPeriodOpen
                ),
            style = MaterialTheme.typography.bodyMedium
        )
        entry.flow?.let { flow ->
            Text(
                text = "${strings.periodFlowLabel}: ${flowLabel(flow, strings)}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (entry.spotting) {
            Text(
                text = strings.periodSpottingLabel,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun CheckInSummary(checkIn: CheckIn, strings: LumiStrings) {
    Column {
        Text(
            text = "${strings.checkInMoodLabel}: ${strings.moodName(checkIn.mood)}",
            style = MaterialTheme.typography.bodyMedium
        )
        if (checkIn.symptoms.isNotEmpty()) {
            Text(
                text = strings.calendarSymptomsOnDay(checkIn.symptoms.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = checkIn.symptoms.joinToString(", ") { strings.symptomName(it.symptom) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun flowLabel(flow: FlowLevel, strings: LumiStrings): String = when (flow) {
    FlowLevel.LIGHT -> strings.periodFlowLight
    FlowLevel.MEDIUM -> strings.periodFlowMedium
    FlowLevel.HEAVY -> strings.periodFlowHeavy
}

// ---------------------------------------------------------------- insights (screen 10)

private data class CycleGap(val from: LocalDate, val to: LocalDate, val days: Int)

private data class InsightsData(
    val gaps: List<CycleGap>,
    val averageCycle: Int?,
    val shortest: Int?,
    val longest: Int?,
    val averagePeriod: Int?,
    val periodSamples: Int,
    val symptomCounts: List<Pair<Symptom, Int>>,
    val moodCounts: List<Pair<Mood, Int>>,
    val checkInCount: Int,
    val averageEnergy: Double?,
    val averageSleep: Double?
)

private fun buildInsights(state: CycleUiState): InsightsData {
    val sorted = state.entries.sortedBy { it.startDate }
    val gaps = sorted.zipWithNext { a, b ->
        CycleGap(a.startDate, b.startDate, ChronoUnit.DAYS.between(a.startDate, b.startDate).toInt())
    }.filter { it.days in 15..60 }

    val lengths = gaps.map { it.days }
    // Only periods she actually ended count. The length she answered at setup is not a
    // measurement, so it never fills in for a missing one.
    val periodDays = sorted.mapNotNull { entry ->
        entry.endDate?.let { end -> (ChronoUnit.DAYS.between(entry.startDate, end) + 1).toInt() }
    }
    val checkIns = state.checkIns.values.toList()

    return InsightsData(
        gaps = gaps.reversed(),
        averageCycle = lengths.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
        shortest = lengths.minOrNull(),
        longest = lengths.maxOrNull(),
        averagePeriod = periodDays.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
        periodSamples = periodDays.size,
        symptomCounts = Symptom.entries
            .map { symptom ->
                symptom to checkIns.count { checkIn -> checkIn.symptoms.any { it.symptom == symptom } }
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second },
        moodCounts = Mood.entries
            .map { mood -> mood to checkIns.count { it.mood == mood } }
            .filter { it.second > 0 },
        checkInCount = checkIns.size,
        averageEnergy = checkIns.mapNotNull { it.energy }.takeIf { it.isNotEmpty() }?.average(),
        averageSleep = checkIns.mapNotNull { it.sleep }.takeIf { it.isNotEmpty() }?.average()
    )
}

@Composable
private fun InsightsBody(state: CycleUiState, strings: LumiStrings, locale: Locale) {
    val insights = buildInsights(state)

    LumiCard {
        Column {
            Text(
                text = strings.insightsCycleLengthTitle,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            if (insights.averageCycle == null) {
                Text(
                    text = strings.insightsNoData,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "${strings.insightsAverage}: ${strings.cycleDaysCount(insights.averageCycle)}",
                    style = MaterialTheme.typography.bodyLarge
                )
                val shortest = insights.shortest
                val longest = insights.longest
                if (shortest != null && longest != null && shortest != longest) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${strings.insightsShortestLongest}: " +
                            "${strings.cycleDaysCount(shortest)} to ${strings.cycleDaysCount(longest)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.insightsFromCycles(insights.gaps.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    LumiCard {
        Column {
            Text(
                text = strings.insightsHistoryTitle,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            if (insights.gaps.isEmpty()) {
                Text(
                    text = strings.insightsNoData,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                insights.gaps.forEach { gap ->
                    Text(
                        text = strings.insightsCycleRow(
                            from = LumiDates.formatShort(gap.from, locale),
                            to = LumiDates.formatShort(gap.to, locale),
                            days = gap.days
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    LumiCard {
        Column {
            Text(
                text = strings.insightsPeriodLengthTitle,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            val averagePeriod = insights.averagePeriod
            if (averagePeriod == null) {
                Text(
                    text = strings.insightsNoData,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "${strings.insightsAverage}: ${strings.cycleDaysCount(averagePeriod)}",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.insightsFromPeriods(insights.periodSamples),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    LumiCard {
        Column {
            Text(
                text = strings.insightsSymptomsTitle,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            if (insights.symptomCounts.isEmpty()) {
                Text(
                    text = strings.insightsNoneLogged,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val most = insights.symptomCounts.first().second.coerceAtLeast(1)
                insights.symptomCounts.forEach { (symptom, count) ->
                    BarRow(
                        label = strings.symptomName(symptom),
                        fraction = count.toFloat() / most,
                        value = strings.insightsTimesLogged(count)
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = strings.insightsFromCheckIns(insights.checkInCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    LumiCard {
        Column {
            Text(text = strings.insightsMoodTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (insights.moodCounts.isEmpty()) {
                Text(
                    text = strings.insightsNoData,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val most = insights.moodCounts.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                insights.moodCounts.forEach { (mood, count) ->
                    BarRow(
                        label = strings.moodName(mood),
                        fraction = count.toFloat() / most,
                        value = strings.insightsTimesLogged(count)
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    LumiCard {
        Column {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.insightsEnergyTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = insights.averageEnergy?.let { "${scale(it)} / 5" }
                            ?: strings.insightsNotEnough,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.insightsSleepTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = insights.averageSleep?.let { "${scale(it)} / 5" }
                            ?: strings.insightsNotEnough,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    Text(
        text = strings.insightsMissingDataNote,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun scale(value: Double): String = String.format(Locale.US, "%.1f", value)

@Composable
private fun BarRow(label: String, fraction: Float, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
