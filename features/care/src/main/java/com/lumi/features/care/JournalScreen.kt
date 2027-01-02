package com.lumi.features.care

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.domain.model.JournalEntry
import com.lumi.domain.model.Language
import com.lumi.domain.model.Mood
import com.lumi.domain.repository.JournalRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/**
 * Screen 18: the journal.
 *
 * What she writes is encrypted on the phone with the same key as the rest of her private data,
 * and it never goes to the AI: the reply engine cannot read it, and nothing here is sent
 * anywhere. Deleting an entry asks first and is red.
 */
@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journal: JournalRepository,
    preferences: PreferencesRepository
) : ViewModel() {

    val language: StateFlow<Language> = preferences.observe()
        .map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.lumi.core.common.AppLanguage.current)

    private val _entries = MutableStateFlow<List<JournalEntry>>(emptyList())
    val entries: StateFlow<List<JournalEntry>> = _entries.asStateFlow()

    init {
        viewModelScope.launch {
            journal.observeAll().collect { _entries.value = it }
        }
    }

    fun save(title: String, body: String, mood: Mood?, tags: List<String>, note: String?) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            journal.add(
                title = title.ifBlank { body.take(40) },
                body = body,
                mood = mood,
                tags = tags,
                privateNote = note
            )
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { journal.delete(id) }
    }
}

private fun moodLabel(mood: Mood, arabic: Boolean): String = when (mood) {
    Mood.CALM -> if (arabic) "هادية" else "Calm"
    Mood.TIRED -> if (arabic) "تعبانة" else "Tired"
    Mood.LOW -> if (arabic) "مكتئبة" else "Low"
    Mood.IRRITABLE -> if (arabic) "متنرفزة" else "Irritable"
    Mood.BRIGHT -> if (arabic) "منورة" else "Bright"
}

@Composable
fun JournalScreen(
    onBack: () -> Unit,
    viewModel: JournalViewModel = hiltViewModel()
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    JournalContent(
        entries = entries,
        language = language,
        onBack = onBack,
        onSave = viewModel::save,
        onDelete = viewModel::delete
    )
}

@Composable
fun JournalContent(
    entries: List<JournalEntry>,
    language: Language,
    onBack: () -> Unit,
    onSave: (String, String, Mood?, List<String>, String?) -> Unit,
    onDelete: (Long) -> Unit,
    /** A render can show the past entries on their own, without the form above them. */
    showComposer: Boolean = true
) {
    val arabic = language == Language.ARABIC
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf<Mood?>(null) }
    var confirmDelete by remember { mutableStateOf<JournalEntry?>(null) }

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
            text = if (arabic) "اليوميات" else "Journal",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (arabic) {
                "مشفّرة على موبايلك، ومش بتتبعت لأي حاجة بره. ليكي لوحدك."
            } else {
                "Encrypted on your phone and never sent anywhere. It stays yours."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (showComposer) LumiCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (arabic) "عنوان" else "Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(if (arabic) "اكتبي اللي في دماغك" else "Write what is on your mind") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4
                )
                Text(
                    text = if (arabic) "حاسة إيه؟" else "How do you feel?",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Mood.entries.take(3).forEach { option ->
                        SelectChip(
                            text = moodLabel(option, arabic),
                            selected = mood == option,
                            onClick = { mood = if (mood == option) null else option }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Mood.entries.drop(3).forEach { option ->
                        SelectChip(
                            text = moodLabel(option, arabic),
                            selected = mood == option,
                            onClick = { mood = if (mood == option) null else option }
                        )
                    }
                }
                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text(if (arabic) "تاجات، بينهم فاصلة" else "Tags, separated by commas") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (arabic) "ملاحظة خاصة" else "A private note") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                LumiPrimaryButton(
                    text = if (arabic) "احفظي" else "Save",
                    onClick = {
                        onSave(
                            title,
                            body,
                            mood,
                            tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            note.ifBlank { null }
                        )
                        title = ""
                        body = ""
                        note = ""
                        tagsText = ""
                        mood = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Text(
            text = if (arabic) "اللي كتبتيه قبل كده" else "What you wrote before",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (entries.isEmpty()) {
            Text(
                text = if (arabic) "مكانك الخاص جاهز وقت ما تحتاجيه." else "Your private little space is ready whenever you need it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            entries.forEach { entry ->
                LumiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = Instant.ofEpochMilli(entry.createdAtMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDate()
                                    .toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        entry.mood?.let { picked ->
                            Text(
                                text = moodLabel(picked, arabic),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (entry.tags.isNotEmpty()) {
                            Text(
                                text = entry.tags.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(text = entry.body, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                        if (entry.privateNote != null) {
                            Text(
                                text = if (arabic) "فيه ملاحظة خاصة" else "Has a private note",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { confirmDelete = entry },
                            colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) { Text(if (arabic) "امسحي" else "Delete") }
                    }
                }
            }
        }
    }

    confirmDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(if (arabic) "تمسحي المدخل ده؟" else "Delete this entry?") },
            text = { Text(if (arabic) "مش هينفع ترجعيه تاني." else "It cannot be brought back.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(entry.id)
                    confirmDelete = null
                }) { Text(if (arabic) "امسحي" else "Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text(if (arabic) "لأ" else "No") }
            }
        )
    }
}

/** Render entry point: fixed entries, no view model. */
@Composable
fun JournalPreview(entries: List<JournalEntry>, language: Language, showComposer: Boolean = true) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        JournalContent(
            entries = entries,
            language = language,
            onBack = {},
            onSave = { _, _, _, _, _ -> },
            onDelete = {},
            showComposer = showComposer
        )
    }
}
