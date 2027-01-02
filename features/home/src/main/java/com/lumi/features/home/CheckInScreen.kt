package com.lumi.features.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.core.common.LumiDates
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.core.designsystem.text.LumiStrings
import com.lumi.domain.model.Language
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import java.util.Locale

/**
 * Screen 07 — the daily check-in.
 *
 * Everything is optional except the mood. Symptoms carry how strong they felt, energy and
 * sleep are a five-step scale that can be left alone, and the note is encrypted on the phone.
 */
@Composable
fun CheckInScreen(onBack: () -> Unit, viewModel: CheckInViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CheckInBody(
        state = state,
        onBack = onBack,
        onMood = viewModel::setMood,
        onToggleSymptom = viewModel::toggleSymptom,
        onSeverity = viewModel::setSeverity,
        onEnergy = viewModel::setEnergy,
        onSleep = viewModel::setSleep,
        onNote = viewModel::setNote,
        onSave = viewModel::save,
        onEditDate = viewModel::edit
    )
}

/** The screen with fixed state, for the rendered previews. */
@Composable
fun CheckInPreview(state: CheckInUiState, initialScroll: Int = 0) {
    CheckInBody(
        state = state,
        initialScroll = initialScroll,
        onBack = {},
        onMood = {},
        onToggleSymptom = {},
        onSeverity = { _, _ -> },
        onEnergy = {},
        onSleep = {},
        onNote = {},
        onSave = {},
        onEditDate = {}
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckInBody(
    state: CheckInUiState,
    onBack: () -> Unit,
    onMood: (Mood) -> Unit,
    onToggleSymptom: (Symptom) -> Unit,
    onSeverity: (Symptom, Int) -> Unit,
    onEnergy: (Int) -> Unit,
    onSleep: (Int) -> Unit,
    onNote: (String) -> Unit,
    onSave: () -> Unit,
    onEditDate: (java.time.LocalDate) -> Unit,
    initialScroll: Int = 0
) {
    val strings = LocalLumiStrings.current
    val locale = if (state.language == Language.ARABIC) Locale("ar") else Locale.ENGLISH

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState(initial = initialScroll))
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
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(
                    text = if (state.isToday) {
                        strings.checkInScreenTitle
                    } else {
                        strings.checkInEditingDate(LumiDates.formatFull(state.editingDate, locale))
                    },
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = LumiDates.formatFull(state.editingDate, locale),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = strings.checkInOnlyMoodNeeded,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))
        LumiCard {
            Column {
                Text(text = strings.checkInMoodLabel, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3
                ) {
                    Mood.entries.forEach { mood ->
                        SelectChip(
                            text = strings.moodName(mood),
                            selected = state.mood == mood,
                            onClick = { onMood(mood) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Column {
                Text(
                    text = strings.checkInSymptomsLabel,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.checkInSymptomsHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Symptom.entries.forEach { symptom ->
                        SelectChip(
                            text = strings.symptomName(symptom),
                            selected = state.symptoms.containsKey(symptom),
                            onClick = { onToggleSymptom(symptom) }
                        )
                    }
                }
                val chosen = Symptom.entries.filter { state.symptoms.containsKey(it) }
                if (chosen.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = strings.checkInSeverityLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    chosen.forEach { symptom ->
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.symptomName(symptom),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            LevelRow(
                                level = state.symptoms[symptom],
                                language = state.language,
                                onChange = { level -> onSeverity(symptom, level) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Column {
                Text(
                    text = strings.checkInEnergyLabel,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(10.dp))
                LevelRow(level = state.energy, language = state.language, onChange = onEnergy)
                Spacer(Modifier.height(6.dp))
                ScaleLabels(low = strings.checkInLow, high = strings.checkInHigh)

                Spacer(Modifier.height(16.dp))
                Text(text = strings.checkInSleepLabel, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                LevelRow(level = state.sleep, language = state.language, onChange = onSleep)
                Spacer(Modifier.height(6.dp))
                ScaleLabels(low = strings.checkInPoor, high = strings.checkInGood)
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = state.note,
            onValueChange = onNote,
            label = { Text(strings.checkInNoteLabel) },
            supportingText = { Text(strings.checkInNoteHint) },
            minLines = 3,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))
        LumiPrimaryButton(
            text = strings.checkInSave,
            onClick = onSave,
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.saved) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.checkInSaved,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        Spacer(Modifier.height(22.dp))
        Text(
            text = strings.checkInRecentTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (state.recent.isEmpty()) {
            Text(
                text = strings.checkInNoneYet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            state.recent.forEach { entry ->
                RecentRow(
                    entry = entry,
                    language = state.language,
                    strings = strings,
                    selected = entry.date == state.editingDate,
                    onClick = { onEditDate(entry.date) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ScaleLabels(low: String, high: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = low,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = high,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Five steps, 1 to 5. Nothing is preselected, and the chosen step can be cleared by tapping it. */
@Composable
private fun LevelRow(
    level: Int?,
    language: Language,
    onChange: (Int) -> Unit
) {
    val locale = if (language == Language.ARABIC) Locale("ar") else Locale.ENGLISH
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..5).forEach { value ->
            val isSelected = level == value
            Surface(
                onClick = { onChange(value) },
                shape = CircleShape,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    1.dp,
                    if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    }
                ),
                modifier = Modifier
                    .size(40.dp)
                    .semantics {
                        selected = isSelected
                        role = Role.Button
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = LumiDates.digits(value.toString(), locale),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentRow(
    entry: com.lumi.domain.model.CheckIn,
    language: Language,
    strings: LumiStrings,
    selected: Boolean,
    onClick: () -> Unit
) {
    val locale = if (language == Language.ARABIC) Locale("ar") else Locale.ENGLISH
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = LumiDates.formatFull(entry.date, locale),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (entry.symptoms.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.symptoms.joinToString(", ") { strings.symptomName(it.symptom) },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = strings.moodName(entry.mood),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
