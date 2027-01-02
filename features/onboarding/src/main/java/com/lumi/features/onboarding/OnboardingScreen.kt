package com.lumi.features.onboarding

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.Regularity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalLumiStrings.current
    val locale = if (state.language == Language.ARABIC) Locale("ar") else Locale.ENGLISH

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        LumiRobot(
            state = if (state.step == 0) LumiState.GREETING else LumiState.IDLE,
            size = 200.dp
        )
        Spacer(Modifier.height(16.dp))

        when (state.step) {
            0 -> WelcomeStep(onNext = viewModel::next)
            1 -> CycleStep(
                state = state,
                locale = locale,
                onDate = viewModel::setLastPeriod,
                onCycleLength = viewModel::setCycleLength,
                onPeriodLength = viewModel::setPeriodLength,
                onRegularity = viewModel::setRegularity,
                onNext = viewModel::next,
                onSkip = viewModel::skipCycleDetails,
                onBack = viewModel::back
            )
            2 -> PreferencesStep(
                state = state,
                onFavourite = viewModel::toggleFavourite,
                onDislike = viewModel::toggleDislike,
                onDietary = viewModel::toggleDietary,
                onAllergies = viewModel::setAllergies,
                onLanguage = viewModel::setLanguage,
                onNext = viewModel::next,
                onBack = viewModel::back
            )
            else -> PersonalityStep(
                state = state,
                onPersonality = viewModel::setPersonality,
                onSchedule = viewModel::setSchedule,
                onFinish = {
                    viewModel.finish()
                    onFinished()
                },
                onBack = viewModel::back
            )
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    val strings = LocalLumiStrings.current
    Text(
        text = strings.welcomeTitle,
        style = MaterialTheme.typography.displaySmall,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = strings.welcomeBody,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(28.dp))
    LumiPrimaryButton(
        text = strings.welcomeStart,
        onClick = onNext,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(16.dp))
    Text(
        text = strings.privacyLine,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CycleStep(
    state: OnboardingState,
    locale: Locale,
    onDate: (LocalDate) -> Unit,
    onCycleLength: (Int?) -> Unit,
    onPeriodLength: (Int?) -> Unit,
    onRegularity: (Regularity) -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalLumiStrings.current
    var showPicker by remember { mutableStateOf(false) }

    Text(text = strings.cycleSetupTitle, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(8.dp))
    Text(
        text = strings.cycleSetupBody,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(20.dp))

    LumiCard {
        Column {
            Text(text = strings.lastPeriodLabel, style = MaterialTheme.typography.titleMedium)
            WhyLine(strings.whyLastPeriod)
            Spacer(Modifier.height(8.dp))
            val label = state.lastPeriodStart?.let { LumiDates.formatFull(it, locale) } ?: strings.pickDate
            LumiSecondaryButton(text = label, onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(18.dp))

            Text(
                text = "${strings.averageCycleLabel}: " + (
                    state.cycleLength?.let { strings.daysCount(it) } ?: strings.cycleLengthUnknown
                    ),
                style = MaterialTheme.typography.titleMedium
            )
            WhyLine(strings.whyCycleLength)
            Spacer(Modifier.height(8.dp))
            StepperRow(
                value = state.cycleLength,
                locale = locale,
                onMinus = { onCycleLength((state.cycleLength ?: 29) - 1) },
                onPlus = { onCycleLength((state.cycleLength ?: 27) + 1) },
                onClear = { onCycleLength(null) }
            )
            Spacer(Modifier.height(18.dp))

            Text(
                text = "${strings.periodLengthLabel}: " + (
                    state.periodLength?.let { strings.daysCount(it) } ?: strings.periodLengthUnknown
                    ),
                style = MaterialTheme.typography.titleMedium
            )
            WhyLine(strings.whyPeriodLength)
            Spacer(Modifier.height(8.dp))
            StepperRow(
                value = state.periodLength,
                locale = locale,
                onMinus = { onPeriodLength((state.periodLength ?: 6) - 1) },
                onPlus = { onPeriodLength((state.periodLength ?: 4) + 1) },
                onClear = { onPeriodLength(null) }
            )
            Spacer(Modifier.height(18.dp))

            Text(text = strings.regularityLabel, style = MaterialTheme.typography.titleMedium)
            WhyLine(strings.whyRegularity)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip(text = strings.regular, selected = state.regularity == Regularity.REGULAR, onClick = { onRegularity(Regularity.REGULAR) })
                SelectChip(text = strings.irregular, selected = state.regularity == Regularity.IRREGULAR, onClick = { onRegularity(Regularity.IRREGULAR) })
                SelectChip(text = strings.notSure, selected = state.regularity == Regularity.UNSURE, onClick = { onRegularity(Regularity.UNSURE) })
            }
        }
    }

    Spacer(Modifier.height(24.dp))
    LumiPrimaryButton(strings.continueLabel, onNext, Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    LumiTextButton(strings.skipLabel, onSkip, Modifier.fillMaxWidth())
    LumiTextButton(strings.backLabel, onBack, Modifier.fillMaxWidth())

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (state.lastPeriodStart ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : androidx.compose.material3.SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= System.currentTimeMillis()
            }
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showPicker = false
                }) { Text(strings.continueLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(strings.backLabel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun WhyLine(text: String) {
    Spacer(Modifier.height(4.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun StepperRow(
    value: Int?,
    locale: Locale,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LumiSecondaryButton(text = "−", onClick = onMinus)
        Text(
            text = value?.let { com.lumi.core.common.LumiDates.digits(it.toString(), locale) }
                ?: LocalLumiStrings.current.cycleLengthUnknown,
            style = MaterialTheme.typography.titleLarge
        )
        LumiSecondaryButton(text = "+", onClick = onPlus)
        if (value != null) LumiTextButton(text = "×", onClick = onClear)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesStep(
    state: OnboardingState,
    onFavourite: (String) -> Unit,
    onDislike: (String) -> Unit,
    onDietary: (String) -> Unit,
    onAllergies: (String) -> Unit,
    onLanguage: (Language) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalLumiStrings.current
    Text(text = strings.prefsTitle, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(8.dp))
    Text(
        text = strings.prefsBody,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(20.dp))

    Text(text = strings.favouriteDrinks, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        state.library.filter { it.kind == com.lumi.domain.model.NourishKind.DRINK }.forEach { item ->
            SelectChip(
                text = item.name(state.language),
                selected = item.id in state.favourites,
                onClick = { onFavourite(item.id) }
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(text = strings.favouriteFoods, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        state.library.filter { it.kind == com.lumi.domain.model.NourishKind.FOOD }.forEach { item ->
            SelectChip(
                text = item.name(state.language),
                selected = item.id in state.favourites,
                onClick = { onFavourite(item.id) }
            )
        }
    }
    Spacer(Modifier.height(20.dp))

    Text(text = strings.dislikesLabel, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        state.library.forEach { item ->
            SelectChip(
                text = item.name(state.language),
                selected = item.id in state.dislikes,
                onClick = { onDislike(item.id) }
            )
        }
    }
    Spacer(Modifier.height(20.dp))

    Text(text = strings.dietaryLabel, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            "vegan" to strings.dietaryVegan,
            "vegetarian" to strings.dietaryVegetarian,
            "dairy-free" to strings.dietaryDairyFree,
            "gluten-free" to strings.dietaryGlutenFree
        ).forEach { (key, label) ->
            SelectChip(text = label, selected = key in state.dietary, onClick = { onDietary(key) })
        }
    }
    Spacer(Modifier.height(20.dp))

    Text(text = strings.allergiesLabel, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = state.allergies,
        onValueChange = onAllergies,
        placeholder = { Text(strings.allergiesHint) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = strings.allergiesScopeNote,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(Modifier.height(20.dp))
    Text(text = strings.languageName, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectChip(text = "English", selected = state.language == Language.ENGLISH, onClick = { onLanguage(Language.ENGLISH) })
        SelectChip(text = "العربية", selected = state.language == Language.ARABIC, onClick = { onLanguage(Language.ARABIC) })
    }

    Spacer(Modifier.height(24.dp))
    LumiPrimaryButton(strings.continueLabel, onNext, Modifier.fillMaxWidth())
    LumiTextButton(strings.backLabel, onBack, Modifier.fillMaxWidth())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalityStep(
    state: OnboardingState,
    onPersonality: (com.lumi.domain.model.LumiPersonality) -> Unit,
    onSchedule: (com.lumi.domain.model.CheckInSchedule) -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalLumiStrings.current
    Text(text = strings.personalityTitle, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(6.dp))
    WhyLine(strings.whyPersonality)
    Spacer(Modifier.height(16.dp))

    PersonalityOption(
        title = strings.gentleTitle,
        body = strings.gentleBody,
        selected = state.personality == com.lumi.domain.model.LumiPersonality.GENTLE,
        onClick = { onPersonality(com.lumi.domain.model.LumiPersonality.GENTLE) }
    )
    Spacer(Modifier.height(10.dp))
    PersonalityOption(
        title = strings.playfulTitle,
        body = strings.playfulBody,
        selected = state.personality == com.lumi.domain.model.LumiPersonality.PLAYFUL,
        onClick = { onPersonality(com.lumi.domain.model.LumiPersonality.PLAYFUL) }
    )
    Spacer(Modifier.height(10.dp))
    PersonalityOption(
        title = strings.balancedTitle,
        body = strings.balancedBody,
        selected = state.personality == com.lumi.domain.model.LumiPersonality.BALANCED,
        onClick = { onPersonality(com.lumi.domain.model.LumiPersonality.BALANCED) }
    )

    Spacer(Modifier.height(24.dp))
    Text(text = strings.talkTitle, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            com.lumi.domain.model.CheckInSchedule.MORNING to strings.scheduleMorning,
            com.lumi.domain.model.CheckInSchedule.AFTERNOON to strings.scheduleAfternoon,
            com.lumi.domain.model.CheckInSchedule.EVENING to strings.scheduleEvening,
            com.lumi.domain.model.CheckInSchedule.CUSTOM to strings.scheduleCustom,
            com.lumi.domain.model.CheckInSchedule.NONE to strings.scheduleNone
        ).forEach { (value, label) ->
            SelectChip(text = label, selected = state.schedule == value, onClick = { onSchedule(value) })
        }
    }

    Spacer(Modifier.height(28.dp))
    LumiPrimaryButton(strings.finishSetup, onFinish, Modifier.fillMaxWidth())
    LumiTextButton(strings.backLabel, onBack, Modifier.fillMaxWidth())
}

@Composable
private fun PersonalityOption(title: String, body: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Renders one onboarding step from a fixed state, for screenshots and previews. */
@Composable
fun OnboardingPreview(state: OnboardingState) {
    val strings = LocalLumiStrings.current
    val locale = if (state.language == Language.ARABIC) Locale("ar") else Locale.ENGLISH
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        LumiRobot(
            state = if (state.step == 0) LumiState.GREETING else LumiState.IDLE,
            size = 200.dp
        )
        Spacer(Modifier.height(16.dp))
        when (state.step) {
            0 -> WelcomeStep(onNext = {})
            1 -> CycleStep(
                state = state,
                locale = locale,
                onDate = {},
                onCycleLength = {},
                onPeriodLength = {},
                onRegularity = {},
                onNext = {},
                onSkip = {},
                onBack = {}
            )
            2 -> PreferencesStep(
                state = state,
                onFavourite = {},
                onDislike = {},
                onDietary = {},
                onAllergies = {},
                onLanguage = {},
                onNext = {},
                onBack = {}
            )
            else -> PersonalityStep(
                state = state,
                onPersonality = {},
                onSchedule = {},
                onFinish = {},
                onBack = {}
            )
        }
    }
}
