package com.lumi.features.care

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.Language
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.CycleRepository
import com.lumi.domain.repository.PreferencesRepository
import com.lumi.domain.summary.SummaryRange
import com.lumi.domain.summary.SummarySection
import com.lumi.domain.summary.VisitSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VisitSummaryState(
    val language: Language = com.lumi.core.common.AppLanguage.current,
    val entries: Int = 0,
    val checkIns: Int = 0
)

@HiltViewModel
class VisitSummaryViewModel @Inject constructor(
    private val cycleRepository: CycleRepository,
    private val checkInRepository: CheckInRepository,
    preferences: PreferencesRepository
) : ViewModel() {

    val state: StateFlow<VisitSummaryState> = combine(
        cycleRepository.observeEntries(),
        checkInRepository.observeAll(),
        preferences.observe()
    ) { entries, checkIns, prefs ->
        VisitSummaryState(
            language = prefs.language,
            entries = entries.size,
            checkIns = checkIns.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VisitSummaryState())

    /**
     * The page itself, built when she asks for it. Nothing is written to disk and nothing is sent:
     * the text goes to the share sheet, and she decides who sees it.
     */
    suspend fun build(
        language: Language,
        symptomName: (Symptom) -> String,
        moodName: (Mood) -> String,
        range: SummaryRange,
        sections: Set<SummarySection>,
        includeSafety: Boolean = true
    ): String = VisitSummary.build(
        entries = cycleRepository.observeEntries().first(),
        checkIns = checkInRepository.observeAll().first(),
        settings = cycleRepository.observeSettings().first(),
        language = language,
        symptomName = { id -> Symptom.entries.firstOrNull { it.id == id }?.let(symptomName) ?: id },
        moodName = { id -> Mood.entries.firstOrNull { it.id == id }?.let(moodName) ?: id },
        range = range,
        sections = sections,
        includeSafety = includeSafety
    )
}

@Composable
fun VisitSummaryScreen(
    onBack: () -> Unit,
    viewModel: VisitSummaryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalLumiStrings.current
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    // Her scope, before anything is built: how far back, and which parts. A summary she hands over
    // should carry what she meant to show and nothing else.
    var rangeDays by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(180L) }
    var sections by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(SummarySection.entries.toSet())
    }
    var draft by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    val build: suspend () -> String = {
        viewModel.build(
            language = state.language,
            symptomName = strings::symptomName,
            moodName = strings::moodName,
            range = SummaryRange.lastDays(rangeDays),
            sections = sections,
            includeSafety = false
        )
    }

    VisitSummaryBody(
        language = state.language,
        entries = state.entries,
        checkIns = state.checkIns,
        rangeDays = rangeDays,
        sections = sections,
        draft = draft,
        onBack = onBack,
        onRange = { days -> rangeDays = days },
        onToggleSection = { section ->
            sections = if (section in sections) sections - section else sections + section
        },
        onPreview = { scope.launch { draft = build() } },
        onEditDraft = { edited -> draft = edited },
        onShare = {
            scope.launch {
                // What she read is what is shared, including anything she changed.
                val text = (draft ?: build()) + "\n\n" + VisitSummary.safetyLines(state.language)
                draft = text
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                runCatching { context.startActivity(Intent.createChooser(send, null)) }
            }
        },
        onClearDraft = { draft = null }
    )
}

@Composable
fun VisitSummaryBody(
    language: Language,
    entries: Int,
    checkIns: Int,
    onBack: () -> Unit,
    onShare: () -> Unit,
    rangeDays: Long = 180,
    sections: Set<SummarySection> = SummarySection.entries.toSet(),
    draft: String? = null,
    onRange: (Long) -> Unit = {},
    onToggleSection: (SummarySection) -> Unit = {},
    onPreview: () -> Unit = {},
    onEditDraft: (String) -> Unit = {},
    onClearDraft: () -> Unit = {}
) {
    val arabic = language == Language.ARABIC
    // The page is read first and edited second: a wall of small text is not a page anyone can
    // check before handing it to a doctor.
    var editing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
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
            text = if (arabic) "ملخص لزيارة الدكتورة" else "A summary for a doctor's visit",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        LumiCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (arabic) {
                        "إنتي اللي تختاري إيه اللي يدخل الملخص، وإيه اللي يتشال. بيتفتح في قائمة المشاركة، " +
                            "فإنتي اللي تختاري مين يشوفه."
                    } else {
                        "You choose what goes in the summary and what stays out. It opens in the share " +
                            "sheet, so you choose who sees it."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (arabic) {
                        "يومياتك وملاحظاتك مش في الملخص، وبيقول كده في آخره."
                    } else {
                        "Your journal and your own notes are not in it, and the page says so at the end."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Text(
            text = if (arabic) "الفترة" else "The period",
            style = MaterialTheme.typography.titleSmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                90L to (if (arabic) "٣ شهور" else "3 months"),
                180L to (if (arabic) "٦ شهور" else "6 months"),
                365L to (if (arabic) "سنة" else "A year")
            ).forEach { (days, label) ->
                com.lumi.core.designsystem.component.SelectChip(
                    text = label,
                    selected = rangeDays == days,
                    onClick = { onRange(days) }
                )
            }
        }

        Text(
            text = if (arabic) "إيه اللي يدخل" else "What goes in",
            style = MaterialTheme.typography.titleSmall
        )
        listOf(
            SummarySection.PERIODS to (if (arabic) "الدورات والمدة بينها" else "Periods and the days between them"),
            SummarySection.SYMPTOMS to (if (arabic) "الأعراض" else "Symptoms"),
            SummarySection.MOODS to (if (arabic) "الحالة" else "Moods"),
            SummarySection.SLEEP_ENERGY to (if (arabic) "النوم والطاقة" else "Sleep and energy")
        ).forEach { (section, label) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = label, style = MaterialTheme.typography.bodyLarge)
                androidx.compose.material3.Switch(
                    checked = section in sections,
                    onCheckedChange = { onToggleSection(section) }
                )
            }
        }

        Text(
            text = if (arabic) {
                "المسجل: $entries دورة، $checkIns تسجيل يومي"
            } else {
                "Recorded: $entries periods, $checkIns check-ins"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (draft == null) {
            LumiPrimaryButton(
                text = if (arabic) "وريني الملخص الأول" else "Show me the summary first",
                onClick = onPreview,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = if (arabic) "ده اللي هيتبعت. تقدري تعدلي فيه قبل ما تبعتي." else "This is what will be sent. You can edit it before you share.",
                style = MaterialTheme.typography.titleSmall
            )
            if (editing) {
                androidx.compose.material3.OutlinedTextField(
                    value = draft,
                    onValueChange = onEditDraft,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 6,
                    textStyle = MaterialTheme.typography.bodySmall
                )
            } else {
                // The same text, laid out as a page: a title, the dates under it, then a heading
                // and its lines for each part. Blocks are separated by a blank line.
                LumiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        draft.split(Regex("""\n\s*\n"""))
                            .map { block -> block.lines().filter { it.isNotBlank() } }
                            .filter { it.isNotEmpty() }
                            .forEachIndexed { blockIndex, block ->
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    block.forEachIndexed { lineIndex, line ->
                                        when {
                                            blockIndex == 0 && lineIndex == 0 -> Text(
                                                text = line,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            blockIndex == 0 -> Text(
                                                text = line,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            lineIndex == 0 -> Text(
                                                text = line,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            else -> Text(
                                                text = line,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                    }
                }
            }
            LumiTextButton(
                text = when {
                    editing -> if (arabic) "خلصت التعديل" else "Done editing"
                    else -> if (arabic) "عدّلي فيه" else "Edit it"
                },
                onClick = { editing = !editing }
            )
            // Shown under the draft, outside the field: she can change what the page says about
            // her, not the line that says what the page is.
            Text(
                text = VisitSummary.safetyLines(language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LumiPrimaryButton(
                text = if (arabic) "شاركي اللي مكتوب" else "Share what is written",
                onClick = onShare,
                modifier = Modifier.fillMaxWidth()
            )
            LumiTextButton(
                text = if (arabic) "امسحي المسودة من الشاشة" else "Clear the draft from the screen",
                onClick = onClearDraft,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = if (arabic) {
                    "لومي مش بتحفظ نسخة من الملخص: اللي بعتيه أو حفظتيه بره التطبيق مش بنقدر نمسحه من هنا."
                } else {
                    "Lumi keeps no copy of the summary. Anything you already sent or saved outside the app cannot be deleted from here."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Render entry point: the screen with fixed counts, no view model. */
@Composable
fun VisitSummaryPreview(language: Language = Language.ARABIC) {
    VisitSummaryBody(
        language = language,
        entries = 4,
        checkIns = 12,
        onBack = {},
        onShare = {}
    )
}

/** Render entry point: the scope choices and the preview she edits before sharing. */
@Composable
fun VisitSummaryPreviewWithDraft(language: Language = Language.ARABIC) {
    VisitSummaryBody(
        language = language,
        entries = 4,
        checkIns = 12,
        onBack = {},
        onShare = {},
        sections = setOf(SummarySection.PERIODS, SummarySection.SYMPTOMS),
        draft = if (language == Language.ARABIC) {
            "ملخص لزيارة الدكتورة\nالتاريخ: 1 يناير 2027\nعدد الدورات المسجلة: 4"
        } else {
            "Summary for a doctor's visit\nDate: 1 January 2027\nPeriods recorded: 4"
        }
    )
}
