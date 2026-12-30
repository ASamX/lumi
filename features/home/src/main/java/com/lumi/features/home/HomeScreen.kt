package com.lumi.features.home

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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.core.common.LumiDates
import com.lumi.core.designsystem.component.EstimateBadge
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.EstimateConfidence
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.Mood
import java.util.Locale

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extra by viewModel.extra.collectAsStateWithLifecycle()
    HomeBody(
        state = state,
        extra = extra,
        onSetLumiState = viewModel::setLumiState,
        onSaveMood = viewModel::saveMood,
        onTalk = viewModel::talk,
        onSignOut = viewModel::signOut,
        onDeleteAccount = viewModel::deleteAccount,
        onAddLastPeriodStart = viewModel::addLastPeriodStart
    )
}

/** Renders the Home screen from a fixed state, for screenshots and previews. */
@Composable
fun HomePreview(state: HomeUiState, extra: HomeViewModel.Extra = HomeViewModel.Extra()) {
    HomeBody(
        state = state,
        extra = extra,
        onSetLumiState = {},
        onSaveMood = {},
        onTalk = {},
        onSignOut = {},
        onDeleteAccount = {},
        onAddLastPeriodStart = {}
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HomeBody(
    state: HomeUiState,
    extra: HomeViewModel.Extra,
    onSetLumiState: (LumiState) -> Unit,
    onSaveMood: (Mood) -> Unit,
    onTalk: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onAddLastPeriodStart: (java.time.LocalDate) -> Unit
) {
    val strings = LocalLumiStrings.current
    val locale = if (state.language == Language.ARABIC) Locale("ar") else Locale.ENGLISH

    val forcedRobotState = com.lumi.core.common.screenshot.ScreenshotOverrides.robotState
    var showTalk by remember { mutableStateOf(false) }
    var showPeriodDialog by remember { mutableStateOf(false) }
    var showAccount by remember { mutableStateOf(false) }
    var showCare by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        val greeting = when (state.partOfDay) {
            0 -> strings.goodMorning
            1 -> strings.goodAfternoon
            else -> strings.goodEvening
        }
        val name = state.userName?.trim().orEmpty()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (name.isEmpty()) greeting else "$greeting, $name",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = com.lumi.core.common.LumiDates.formatMonthDay(
                        java.time.LocalDate.now(),
                        locale
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.IconButton(onClick = { showAccount = true }) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = strings.authSignIn,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // Lumi hero
        LumiCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LumiRobot(state = forcedRobotState ?: state.lumiState, size = 150.dp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = strings.lumiHello,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                LumiPrimaryButton(
                    text = strings.talkToLumi,
                    onClick = {
                        onSetLumiState(LumiState.GREETING)
                        showTalk = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Cycle estimate
        LumiCard {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = strings.cycleCardTitle, style = MaterialTheme.typography.titleLarge)
                    if (state.estimate.hasData) EstimateBadge(strings.estimateOnly)
                }
                Spacer(Modifier.height(10.dp))
                if (!state.estimate.hasData) {
                    Text(text = strings.noDataTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.noDataBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val days = state.estimate.daysUntilNext?.toInt() ?: 0
                    Text(
                        text = if (state.estimate.isLate) strings.lateBy(days) else strings.expectedIn(days),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    state.estimate.nextPeriodStart?.let { next ->
                        Text(
                            text = LumiDates.formatFull(next, locale),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (state.estimate.confidence) {
                            EstimateConfidence.BASED_ON_HISTORY -> strings.confidenceHistory(state.estimate.cyclesUsed)
                            EstimateConfidence.ROUGH -> strings.confidenceRough()
                            EstimateConfidence.NONE -> strings.estimateOnly
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (state.estimate.phase == CyclePhase.MENSTRUAL) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = phaseLabel(state.estimate.phase, strings),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    state.estimate.pmsWindowStart?.let { pms ->
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.pmsAround(LumiDates.formatShort(pms, locale)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.todayMood?.let { strings.checkInDone(moodLabel(it, strings)) }
                        ?: strings.checkInPending,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                LumiSecondaryButton(
                    text = strings.addLastPeriod,
                    onClick = { showPeriodDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.estimateNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Quick check-in
        LumiCard {
            Column {
                Text(text = strings.checkInTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3
                ) {
                    Mood.entries.forEach { mood ->
                        SelectChip(
                            text = moodLabel(mood, strings),
                            selected = state.todayMood == mood,
                            onClick = { onSaveMood(mood) }
                        )
                    }
                }
                if (extra.checkInSaved) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = strings.checkInSaved,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Suggestion
        state.suggestion?.let { item ->
            LumiCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                Column {
                    Text(text = strings.suggestionTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.name(state.language),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.quantity(state.language),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.why(state.language),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.selfCareToday,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        LumiCard {
            Column {
                Text(text = strings.takeCare, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.careQuickBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LumiSecondaryButton(
                    text = strings.careQuickCta,
                    onClick = { showCare = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        // The navigation bar is drawn by the shell; this keeps the last card clear of it.
        Spacer(Modifier.height(96.dp))
    }

    if (showCare) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCare = false },
            title = { Text(strings.takeCare) },
            text = { Text(strings.careQuickDone) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showCare = false }) {
                    Text(strings.careDialogClose)
                }
            }
        )
    }

    if (showTalk) {
        ModalBottomSheet(
            onDismissRequest = { showTalk = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            TalkSheet(
                messages = extra.messages,
                onSend = onTalk,
                lumiState = state.lumiState,
                language = state.language
            )
        }
    }

    if (showAccount) {
        ModalBottomSheet(
            onDismissRequest = { showAccount = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            AccountSheet(
                name = state.userName,
                onSignOut = {
                    showAccount = false
                    onSignOut()
                },
                onDelete = {
                    showAccount = false
                    onDeleteAccount()
                }
            )
        }
    }

    if (showPeriodDialog) {
        PeriodDialog(
            onDismiss = { showPeriodDialog = false },
            onConfirm = { date ->
                onAddLastPeriodStart(date)
                showPeriodDialog = false
            }
        )
    }
}

@Composable
private fun TalkSheet(
    messages: List<com.lumi.domain.model.LumiMessage>,
    onSend: (String) -> Unit,
    lumiState: LumiState,
    language: Language
) {
    val strings = LocalLumiStrings.current
    var input by remember { mutableStateOf("") }
    Column(modifier = Modifier.padding(20.dp)) {
        Text(text = strings.lumiSheetTitle, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.lumiOfflineNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            LumiRobot(state = lumiState, size = 120.dp)
        }
        messages.takeLast(3).forEach { message ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = message.text(language),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium)
                    .padding(12.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text(strings.sayAnything) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        )
        Spacer(Modifier.height(12.dp))
        LumiPrimaryButton(
            text = strings.send,
            onClick = {
                if (input.isNotBlank()) {
                    onSend(input)
                    input = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AccountSheet(name: String?, onSignOut: () -> Unit, onDelete: () -> Unit) {
    val strings = LocalLumiStrings.current
    Column(modifier = Modifier.padding(24.dp)) {
        Text(
            text = name?.takeIf { it.isNotBlank() } ?: strings.authName,
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(20.dp))
        LumiSecondaryButton(text = strings.authSignOut, onClick = onSignOut, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        LumiTextButton(text = strings.authDeleteAccount, onClick = onDelete, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodDialog(onDismiss: () -> Unit, onConfirm: (java.time.LocalDate) -> Unit) {
    val strings = LocalLumiStrings.current
    val pickerState = androidx.compose.material3.rememberDatePickerState(
        selectableDates = object : androidx.compose.material3.SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= System.currentTimeMillis()
        }
    )
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            LumiTextButton(text = strings.continueLabel, onClick = {
                val millis = pickerState.selectedDateMillis
                if (millis != null) {
                    onConfirm(
                        java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneOffset.UTC)
                            .toLocalDate()
                    )
                }
            })
        },
        dismissButton = { LumiTextButton(text = strings.backLabel, onClick = onDismiss) }
    ) {
        androidx.compose.material3.DatePicker(state = pickerState)
    }
}

@Composable
private fun moodLabel(mood: Mood, strings: com.lumi.core.designsystem.text.LumiStrings): String =
    when (mood) {
        Mood.CALM -> strings.moodCalm
        Mood.TIRED -> strings.moodTired
        Mood.LOW -> strings.moodLow
        Mood.IRRITABLE -> strings.moodIrritable
        Mood.BRIGHT -> strings.moodBright
    }

private fun phaseLabel(phase: CyclePhase, strings: com.lumi.core.designsystem.text.LumiStrings): String =
    when (phase) {
        CyclePhase.MENSTRUAL -> strings.phaseMenstrual
        CyclePhase.FOLLICULAR -> strings.phaseFollicular
        CyclePhase.OVULATION -> strings.phaseOvulation
        CyclePhase.LUTEAL -> strings.phaseLuteal
        CyclePhase.UNKNOWN -> ""
    }
