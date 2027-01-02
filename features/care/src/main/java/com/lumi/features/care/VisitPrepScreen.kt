package com.lumi.features.care

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.domain.care.VisitPrepRules
import com.lumi.domain.care.VisitQuestion
import com.lumi.domain.model.Language
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VisitPrepState(
    val language: Language = com.lumi.core.common.AppLanguage.current,
    val questions: List<VisitQuestion> = emptyList(),
    val notes: String = ""
)

/**
 * Before a visit: the questions she wants to ask, ticked off as she asks them, and a place for
 * what the doctor said afterwards. It sits in front of the doctor summary because it is the same
 * moment, not a second feature.
 */
@HiltViewModel
class VisitPrepViewModel @Inject constructor(
    private val preferences: PreferencesRepository
) : ViewModel() {

    val state: StateFlow<VisitPrepState> = combine(
        preferences.observe(),
        preferences.observeVisitQuestions(),
        preferences.observeVisitNotes()
    ) { prefs, questions, notes ->
        VisitPrepState(language = prefs.language, questions = questions, notes = notes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VisitPrepState())

    fun add(text: String) {
        viewModelScope.launch { preferences.addVisitQuestion(text) }
    }

    fun toggle(question: VisitQuestion) {
        viewModelScope.launch { preferences.setVisitQuestionAsked(question.id, !question.asked) }
    }

    fun remove(id: Long) {
        viewModelScope.launch { preferences.removeVisitQuestion(id) }
    }

    fun saveNotes(text: String) {
        viewModelScope.launch { preferences.setVisitNotes(text) }
    }
}

@Composable
fun VisitPrepScreen(
    onBack: () -> Unit,
    onOpenSummary: () -> Unit,
    viewModel: VisitPrepViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    VisitPrepBody(
        language = state.language,
        questions = state.questions,
        notes = state.notes,
        onBack = onBack,
        onAdd = viewModel::add,
        onToggle = viewModel::toggle,
        onRemove = viewModel::remove,
        onSaveNotes = viewModel::saveNotes,
        onOpenSummary = onOpenSummary
    )
}

@Composable
fun VisitPrepBody(
    language: Language,
    questions: List<VisitQuestion>,
    notes: String,
    onBack: () -> Unit = {},
    onAdd: (String) -> Unit = {},
    onToggle: (VisitQuestion) -> Unit = {},
    onRemove: (Long) -> Unit = {},
    onSaveNotes: (String) -> Unit = {},
    onOpenSummary: () -> Unit = {}
) {
    val arabic = language == Language.ARABIC
    var draft by remember { mutableStateOf("") }
    // Follows the saved notes when they change, without fighting what she is typing now.
    var noteDraft by remember(notes) { mutableStateOf(notes) }
    var saved by remember { mutableStateOf(false) }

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
            text = if (arabic) "قبل الزيارة" else "Before the visit",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (arabic) {
                "اكتبي الأسئلة اللي عايزة تسأليها هنا، وعلّمي عليها لما تسأليها. بتفضل على تليفونك."
            } else {
                "Write down what you want to ask here, and tick it off once you have asked. It stays on your phone."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = {
                    Text(if (arabic) "سؤال للدكتورة" else "A question for the doctor")
                },
                textStyle = MaterialTheme.typography.bodyMedium
            )
            LumiSecondaryButton(
                text = if (arabic) "ضيفي" else "Add",
                onClick = {
                    onAdd(draft)
                    draft = ""
                }
            )
        }

        if (questions.isEmpty()) {
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (arabic) {
                        "لسه مفيش أسئلة. أول حاجة في دماغك اكتبيها فوق، وأنا هحفظها."
                    } else {
                        "No questions yet. Write the first one above and I'll keep it."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Text(
                text = if (arabic) {
                    "لسه ${VisitPrepRules.stillToAsk(questions)} من ${questions.size}"
                } else {
                    "${VisitPrepRules.stillToAsk(questions)} of ${questions.size} still to ask"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        questions.forEach { question ->
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = question.asked,
                        onCheckedChange = { onToggle(question) }
                    )
                    Text(
                        text = question.text,
                        style = MaterialTheme.typography.bodyLarge,
                        // Ticked means asked. The line stays readable: it is what she said she
                        // wanted to ask, and it is still worth reading at the end of the visit.
                        textDecoration = if (question.asked) TextDecoration.LineThrough else null,
                        color = if (question.asked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onRemove(question.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = if (arabic) "امسحي السؤال" else "Delete the question",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Text(
            text = if (arabic) "بعد الزيارة" else "After the visit",
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = if (arabic) {
                "اكتبي اللي الدكتورة قالته أو اللي اتفقتم عليه، وإنتي لسه فاكرة. ده ليكي، مش في الملخص."
            } else {
                "Write what the doctor said or what you agreed, while it is still fresh. This is yours; it is not in the summary."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = noteDraft,
            onValueChange = {
                noteDraft = it
                saved = false
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            placeholder = {
                Text(if (arabic) "ملاحظات بعد الزيارة" else "Notes after the visit")
            },
            textStyle = MaterialTheme.typography.bodyMedium
        )
        LumiSecondaryButton(
            text = if (arabic) "احفظي الملاحظات" else "Save the notes",
            onClick = {
                onSaveNotes(noteDraft)
                saved = true
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (saved) {
            Text(
                text = if (arabic) "اتحفظت على تليفونك." else "Saved on your phone.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        LumiPrimaryButton(
            text = if (arabic) "الملخص للدكتورة" else "The summary for the doctor",
            onClick = onOpenSummary,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = if (arabic) {
                "الأسئلة والملاحظات دي على تليفونك: مش بتتبعت لحسابك، ومش بتنزل في الملخص لوحدها."
            } else {
                "These questions and notes stay on your phone: they are not copied to your account, and they are not added to the summary on their own."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Render entry point: the list with a few questions, no view model. */
@Composable
fun VisitPrepPreview(language: Language = Language.ARABIC) {
    VisitPrepBody(
        language = language,
        questions = listOf(
            VisitQuestion(1L, if (language == Language.ARABIC) "أسأل عن الألم في أول يوم" else "Ask about the pain on the first day", asked = true),
            VisitQuestion(2L, if (language == Language.ARABIC) "التحاليل محتاجة صيام؟" else "Does the blood test need fasting?"),
            VisitQuestion(3L, if (language == Language.ARABIC) "أغير حبوب الحديد؟" else "Should I change the iron tablets?")
        ),
        notes = if (language == Language.ARABIC) {
            "قالت أرجع بعد تلات شهور، وأكمل الحديد."
        } else {
            "She said to come back in three months and to keep taking the iron."
        }
    )
}
