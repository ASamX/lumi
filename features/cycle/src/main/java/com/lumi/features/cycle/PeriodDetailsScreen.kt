package com.lumi.features.cycle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.core.common.LumiDates
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.FlowLevel
import com.lumi.domain.model.Language
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/** Screen 09 — the details of one recorded period. */
@Composable
fun PeriodDetailsScreen(
    onBack: () -> Unit,
    viewModel: PeriodDetailsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PeriodDetailsBody(
        state = state,
        onBack = onBack,
        onStartDate = viewModel::setStartDate,
        onEndDate = viewModel::setEndDate,
        onFlow = viewModel::setFlow,
        onSpotting = viewModel::setSpotting,
        onNotes = viewModel::setNotes,
        onSave = { viewModel.save(onBack) },
        onDelete = { viewModel.delete(onBack) }
    )
}

/** The screen with fixed state, for the rendered previews. */
@Composable
fun PeriodDetailsPreview(state: PeriodDetailsUiState) {
    PeriodDetailsBody(
        state = state,
        onBack = {},
        onStartDate = {},
        onEndDate = {},
        onFlow = {},
        onSpotting = {},
        onNotes = {},
        onSave = {},
        onDelete = {}
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PeriodDetailsBody(
    state: PeriodDetailsUiState,
    onBack: () -> Unit,
    onStartDate: (LocalDate) -> Unit,
    onEndDate: (LocalDate?) -> Unit,
    onFlow: (FlowLevel?) -> Unit,
    onSpotting: (Boolean) -> Unit,
    onNotes: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalLumiStrings.current
    val locale = if (state.language == Language.ARABIC) Locale("ar") else Locale.ENGLISH
    val entry: CycleEntry = state.entry ?: CycleEntry(0, LocalDate.now(), 0)
    var showPicker by remember { mutableStateOf(false) }
    var showStartPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.backLabel
                )
            }
            Text(
                text = strings.periodDetailsTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Column {
                Text(
                    text = strings.periodStartLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = LumiDates.formatFull(entry.startDate, locale),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(2.dp))
                // She can correct the record herself; a future date is refused and said out loud.
                TextButton(onClick = { showStartPicker = true }) {
                    Text(text = strings.periodEditStart, style = MaterialTheme.typography.labelLarge)
                }
                if (state.refusedFutureStart) {
                    Text(
                        text = strings.periodStartFuture,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.periodEndLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.endDate?.let { LumiDates.formatFull(it, locale) }
                        ?: strings.calendarPeriodOpen,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.periodEndHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    TextButton(onClick = { showPicker = true }) {
                        Text(strings.pickDate, style = MaterialTheme.typography.labelLarge)
                    }
                    if (entry.endDate != null) {
                        TextButton(onClick = { onEndDate(null) }) {
                            Text(strings.periodClearDate, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.periodFlowLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowLevel.entries.forEach { flow ->
                        SelectChip(
                            text = flowLabel(flow, strings),
                            selected = entry.flow == flow,
                            onClick = { onFlow(flow) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.periodSpottingLabel,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Switch(checked = entry.spotting, onCheckedChange = onSpotting)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = entry.notes.orEmpty(),
            onValueChange = onNotes,
            label = { Text(strings.periodNotesLabel) },
            supportingText = { Text(strings.checkInNoteHint) },
            minLines = 3,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.periodEstimateNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))
        LumiPrimaryButton(
            text = strings.periodSave,
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.saved) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.periodSaved,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { confirmDelete = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = strings.periodDelete,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(28.dp))
    }

    if (showStartPicker) {
        val startState = rememberDatePickerState(
            initialSelectedDateMillis = entry.startDate
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= System.currentTimeMillis()
            }
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startState.selectedDateMillis?.let { millis ->
                        onStartDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showStartPicker = false
                }) { Text(strings.continueLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text(strings.periodCancel) }
            }
        ) {
            DatePicker(state = startState)
        }
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (entry.endDate ?: entry.startDate)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val day = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !day.isBefore(entry.startDate) && !day.isAfter(LocalDate.now())
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onEndDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showPicker = false
                }) { Text(strings.continueLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(strings.periodCancel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(strings.periodDeleteTitle) },
            text = { Text(strings.periodDeleteBody) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(strings.periodDeleteConfirm) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(strings.periodCancel) }
            }
        )
    }
}

@Composable
private fun flowLabel(flow: FlowLevel, strings: com.lumi.core.designsystem.text.LumiStrings): String =
    when (flow) {
        FlowLevel.LIGHT -> strings.periodFlowLight
        FlowLevel.MEDIUM -> strings.periodFlowMedium
        FlowLevel.HEAVY -> strings.periodFlowHeavy
    }
