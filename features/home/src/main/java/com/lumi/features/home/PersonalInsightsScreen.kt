package com.lumi.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.domain.insights.Evidence
import com.lumi.domain.insights.Observation
import com.lumi.domain.insights.HistorySeries
import com.lumi.domain.insights.PersonalHistory
import com.lumi.domain.insights.PersonalInsights
import com.lumi.domain.insights.TimelineEntry
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import com.lumi.domain.model.Language
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * Screen 23: personal insights.
 *
 * Each observation shows what it was built from, how many entries and days, the range it covers
 * and how strong the evidence is. A thin one is labelled thin, and dismissing it means it does not
 * come back.
 */
@HiltViewModel
class PersonalInsightsViewModel @Inject constructor(
    checkIns: CheckInRepository,
    cycles: com.lumi.domain.repository.CycleRepository,
    private val preferences: PreferencesRepository
) : ViewModel() {

    private val dismissed = MutableStateFlow<Set<String>>(emptySet())
    private val _observations = MutableStateFlow<List<Observation>>(emptyList())
    val observations: StateFlow<List<Observation>> = _observations.asStateFlow()

    /** The timeline and the two histories, drawn from the same check-ins as the observations. */
    private val _timeline = MutableStateFlow<List<TimelineEntry>>(emptyList())
    val timeline: StateFlow<List<TimelineEntry>> = _timeline.asStateFlow()
    private val _moodHistory = MutableStateFlow<HistorySeries?>(null)
    val moodHistory: StateFlow<HistorySeries?> = _moodHistory.asStateFlow()
    private val _symptomHistory = MutableStateFlow<HistorySeries?>(null)
    val symptomHistory: StateFlow<HistorySeries?> = _symptomHistory.asStateFlow()

    val language: StateFlow<Language> = preferences.observe()
        .map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Language.ARABIC)

    init {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                checkIns.observeAll(),
                cycles.observeEntries()
            ) { all, entries -> all to entries }.collect { (all, entries) ->
                val today = LocalDate.now()
                _observations.value = PersonalInsights.observations(all, today, dismissed.value)
                _timeline.value = PersonalHistory.timeline(entries, all, today)
                _moodHistory.value = PersonalHistory.moodHistory(all, today)
                _symptomHistory.value = PersonalHistory.symptomHistory(all, today)
            }
        }
    }

    fun dismiss(id: String) {
        dismissed.value = dismissed.value + id
        _observations.value = _observations.value.filterNot { it.id == id }
    }
}

@Composable
fun PersonalInsightsScreen(
    onBack: () -> Unit,
    onCorrect: () -> Unit,
    viewModel: PersonalInsightsViewModel = hiltViewModel()
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val observations by viewModel.observations.collectAsStateWithLifecycle()
    val timeline by viewModel.timeline.collectAsStateWithLifecycle()
    val moodHistory by viewModel.moodHistory.collectAsStateWithLifecycle()
    val symptomHistory by viewModel.symptomHistory.collectAsStateWithLifecycle()
    PersonalInsightsContent(
        observations = observations,
        language = language,
        onBack = onBack,
        onCorrect = onCorrect,
        onDismiss = viewModel::dismiss,
        timeline = timeline,
        moodHistory = moodHistory,
        symptomHistory = symptomHistory
    )
}

@Composable
fun PersonalInsightsContent(
    observations: List<Observation>,
    language: Language,
    onBack: () -> Unit,
    onCorrect: () -> Unit,
    onDismiss: (String) -> Unit,
    timeline: List<TimelineEntry> = emptyList(),
    moodHistory: HistorySeries? = null,
    symptomHistory: HistorySeries? = null
) {
    val arabic = language == Language.ARABIC
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = if (arabic) "رجوع" else "Back", onClick = onBack)
            Spacer(Modifier.weight(1f))
        }
        Text(
            text = if (arabic) "حاجات لاحظتها" else "Things I noticed",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (arabic) {
                "كل حاجة هنا مبنية على اللي سجلتيه إنتي، ومكتوب جنبها الدليل."
            } else {
                "Everything here comes from what you logged, with the evidence beside it."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (observations.isEmpty()) {
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (arabic) {
                        "لسه مفيش حاجة واضحة. سجلي كام يوم وأنا هرجع أقولك."
                    } else {
                        "Nothing clear yet. Log a few days and I'll come back to you."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        if (timeline.isNotEmpty()) {
            Text(
                text = if (arabic) "الخط الزمني" else "The timeline",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = if (arabic) {
                    "اللي سجلتيه، من الأحدث للأقدم. الأيام اللي مسجلتيهاش مش موجودة، ومش محسوبة."
                } else {
                    "What you recorded, newest first. Days you did not log are not here and are not counted."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    timeline.forEach { entry ->
                        val locale = if (arabic) java.util.Locale("ar") else java.util.Locale.ENGLISH
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = com.lumi.core.common.LumiDates.formatShort(entry.date, locale),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (arabic) entry.labelAr else entry.labelEn,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val detail = if (arabic) entry.detailAr else entry.detailEn
                            if (detail != null) {
                                Text(
                                    text = "· $detail",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        listOfNotNull(moodHistory, symptomHistory).forEach { series ->
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (arabic) series.titleAr else series.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tallest = series.maxDays.coerceAtLeast(1)
                        series.points.forEach { point ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((6 + 54 * point.days / tallest).dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.primary.copy(
                                                alpha = if (point.days == 0) 0.12f else 0.45f
                                            ),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                )
                                Text(
                                    // A week with nothing logged says nothing, rather than a zero
                                    // that reads like a measured answer.
                                    text = if (point.days == 0) "·" else point.days.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        text = (if (arabic) "${series.usedDays} يوم سجلتيه · " else
                            "${series.usedDays} days you logged · ") + when (series.evidence) {
                            Evidence.STRONG -> if (arabic) "الدليل قوي" else "Strong evidence"
                            Evidence.SOME -> if (arabic) "الدليل متوسط" else "Some evidence"
                            Evidence.THIN -> if (arabic) "لسه مش واضح" else "Not clear yet"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (arabic) {
                            "كل عمود أسبوع، والرقم عدد الأيام اللي سجلتي فيها. ده عدد مش تقييم."
                        } else {
                            "Each bar is a week and the number is how many days you logged it. A count, not a score."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        observations.forEach { observation ->
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (arabic) observation.titleAr else observation.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (arabic) observation.bodyAr else observation.bodyEn,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    // Dates in words, in her language: an ISO range flips inside Arabic text.
                    val locale = if (arabic) java.util.Locale("ar") else java.util.Locale.ENGLISH
                    val range = if (arabic) {
                        "من ${com.lumi.core.common.LumiDates.formatShort(observation.from, locale)} " +
                            "لحد ${com.lumi.core.common.LumiDates.formatShort(observation.to, locale)}"
                    } else {
                        "from ${com.lumi.core.common.LumiDates.formatShort(observation.from, locale)} " +
                            "to ${com.lumi.core.common.LumiDates.formatShort(observation.to, locale)}"
                    }
                    Text(
                        text = (if (arabic) "من ${observation.usedEntries} تسجيل · ${observation.usedDays} يوم · " else
                            "from ${observation.usedEntries} entries · ${observation.usedDays} days · ") + range,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = when (observation.evidence) {
                            Evidence.STRONG -> if (arabic) "الدليل قوي" else "Strong evidence"
                            Evidence.SOME -> if (arabic) "الدليل متوسط" else "Some evidence"
                            Evidence.THIN -> if (arabic) "لسه مش واضح" else "Not clear yet"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (observation.evidence == Evidence.THIN) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LumiTextButton(
                            text = if (arabic) "صحّحي" else "Correct it",
                            onClick = onCorrect
                        )
                        LumiTextButton(
                            text = if (arabic) "مش صح" else "Not right",
                            onClick = { onDismiss(observation.id) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Render entry point: the whole screen, timeline and histories included, from a fixed set of
 * check-ins so the picture is the same every time it is drawn.
 */
@Composable
fun PersonalInsightsFullPreview(language: Language) {
    val today = java.time.LocalDate.of(2027, 1, 1)
    val checkIns = (0 until 22).map { index ->
        com.lumi.domain.model.CheckIn(
            id = index.toLong(),
            date = today.minusDays(index * 2L),
            mood = if (index % 3 == 0) Mood.TIRED else Mood.CALM,
            note = null,
            createdAtMillis = 0L,
            symptoms = if (index % 2 == 0) {
                listOf(com.lumi.domain.model.SymptomSeverity(Symptom.CRAMPS, 3))
            } else {
                emptyList()
            }
        )
    }
    val entries = listOf(
        com.lumi.domain.model.CycleEntry(
            id = 1L,
            startDate = today.minusDays(20),
            createdAtMillis = 0L,
            endDate = today.minusDays(16)
        )
    )
    PersonalInsightsContent(
        observations = PersonalInsights.observations(checkIns, today),
        language = language,
        onBack = {},
        onCorrect = {},
        onDismiss = {},
        timeline = PersonalHistory.timeline(entries, checkIns, today, moodName = { it.name.lowercase() }),
        moodHistory = PersonalHistory.moodHistory(checkIns, today, moodName = { it.name.lowercase() }),
        symptomHistory = PersonalHistory.symptomHistory(checkIns, today)
    )
}

/** Render entry point: fixed observations, no view model. */
@Composable
fun PersonalInsightsPreview(observations: List<Observation>, language: Language) {
    var current by remember { mutableStateOf(observations) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PersonalInsightsContent(
            observations = current,
            language = language,
            onBack = {},
            onCorrect = {},
            onDismiss = { id -> current = current.filterNot { it.id == id } }
        )
    }
}
