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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.domain.memory.MemoryDraft
import com.lumi.domain.memory.MemoryRecord
import com.lumi.domain.memory.MemorySensitivity
import com.lumi.domain.memory.MemorySource
import com.lumi.domain.memory.MemoryStore
import com.lumi.domain.memory.MemoryType
import com.lumi.domain.model.Language
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Everything Lumi remembers, hers to read and hers to delete.
 *
 * A read-only list with the source of each row, because a memory she cannot see is a memory she
 * cannot trust. Journal entries are never here: this screen only knows what she tapped to keep.
 */
@HiltViewModel
class MemoryViewModel @Inject constructor(
    private val store: MemoryStore,
    preferences: PreferencesRepository
) : ViewModel() {

    /** The screen speaks whichever language the app is in. */
    val language: StateFlow<Language> = preferences.observe()
        .map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Language.ARABIC)

    private val _records = MutableStateFlow<List<MemoryRecord>>(emptyList())
    val records: StateFlow<List<MemoryRecord>> = _records.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { _records.value = store.all() }
    }

    fun forget(id: String) {
        viewModelScope.launch {
            store.forget(id, System.currentTimeMillis())
            _records.value = store.all()
        }
    }

    fun forgetAll() {
        viewModelScope.launch {
            store.forgetAll(System.currentTimeMillis())
            _records.value = store.all()
        }
    }
}

/** The words this screen uses, in both languages. */
private data class MemoryCopy(
    val title: String,
    val back: String,
    val empty: String,
    val emptyHint: String,
    val delete: String,
    val clearAll: String,
    val clearTitle: String,
    val clearBody: String,
    val cancel: String,
    val confirmClear: String,
    val sourceSettings: String,
    val sourcePinned: String,
    val sourceRated: String,
    val sourceChat: String,
    val typeLabels: Map<MemoryType, String>,
    val safetyNote: String
)

private fun copyFor(language: Language): MemoryCopy = if (language == Language.ARABIC) {
    MemoryCopy(
        title = "اللي لومي فاكراه",
        back = "رجوع",
        empty = "لسه مفيش حاجة محفوظة.",
        emptyHint = "لومي مش بتحفظ حاجة من الكلام لوحدها. لما تحبي تحفظي حاجة، هتظهر هنا.",
        delete = "امسحي",
        clearAll = "امسحي كل حاجة",
        clearTitle = "تمسحي كل اللي لومي فاكراه؟",
        clearBody = "ده بيمسح الذكريات بس. دورتك وكلامك في الشات مش هيتأثروا.",
        cancel = "لأ",
        confirmClear = "امسحي",
        sourceSettings = "محفوظة من الإعدادات",
        sourcePinned = "إنتي طلبتي نحفظها",
        sourceRated = "إنتي قيّمتيها",
        sourceChat = "إنتي وافقتي عليها",
        typeLabels = mapOf(
            MemoryType.FOOD_PREFERENCE to "أكل بتحبيه",
            MemoryType.DISLIKED_INGREDIENT to "حاجة مش بتحبيها",
            MemoryType.ALLERGY to "حساسية",
            MemoryType.RELAXATION_ACTIVITY to "حاجة بتريحك",
            MemoryType.HELPFUL_SUGGESTION to "اقتراح ساعدك",
            MemoryType.NOT_HELPFUL_SUGGESTION to "اقتراح مكانش مناسب",
            MemoryType.PINNED_FACT to "حاجة طلبتي نحفظها",
            MemoryType.TOPIC_BOOKMARK to "موضوع كنا بنتكلم فيه"
        ),
        safetyNote = "ده هيتخزن على موبايلك بس، وتقدري تمسحيه أي وقت."
    )
} else {
    MemoryCopy(
        title = "What Lumi remembers",
        back = "Back",
        empty = "Nothing saved yet.",
        emptyHint = "Lumi never saves anything from what you say on her own. When you keep something, it shows up here.",
        delete = "Delete",
        clearAll = "Clear all memory",
        clearTitle = "Clear everything Lumi remembers?",
        clearBody = "This clears memories only. Your cycle records and your chat stay where they are.",
        cancel = "No",
        confirmClear = "Clear",
        sourceSettings = "Saved in settings",
        sourcePinned = "You asked me to keep it",
        sourceRated = "You rated it",
        sourceChat = "You confirmed it",
        typeLabels = mapOf(
            MemoryType.FOOD_PREFERENCE to "A food you like",
            MemoryType.DISLIKED_INGREDIENT to "Something you don't like",
            MemoryType.ALLERGY to "An allergy",
            MemoryType.RELAXATION_ACTIVITY to "Something that relaxes you",
            MemoryType.HELPFUL_SUGGESTION to "A suggestion that helped",
            MemoryType.NOT_HELPFUL_SUGGESTION to "A suggestion that didn't fit",
            MemoryType.PINNED_FACT to "Something you asked me to keep",
            MemoryType.TOPIC_BOOKMARK to "A topic we were on"
        ),
        safetyNote = "This is stored on your phone only, and you can delete it any time."
    )
}

private fun sourceLabel(source: MemorySource, copy: MemoryCopy): String = when (source) {
    MemorySource.SETTINGS -> copy.sourceSettings
    MemorySource.PINNED_BY_HER -> copy.sourcePinned
    MemorySource.RATED_BY_HER -> copy.sourceRated
    MemorySource.CONFIRMED_IN_CHAT -> copy.sourceChat
}

@Composable
fun MemoryScreen(
    onBack: () -> Unit,
    onOpenInsights: () -> Unit = {},
    viewModel: MemoryViewModel = hiltViewModel()
) {
    val records by viewModel.records.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    MemoryContent(
        records = records,
        language = language,
        onBack = onBack,
        onDelete = viewModel::forget,
        onClearAll = viewModel::forgetAll,
        onOpenInsights = onOpenInsights
    )
}

@Composable
fun MemoryContent(
    records: List<MemoryRecord>,
    language: Language,
    onBack: () -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenInsights: () -> Unit = {}
) {
    val copy = copyFor(language)
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LumiTextButton(text = copy.back, onClick = onBack)
            Spacer(Modifier.weight(1f))
        }
        Text(
            text = copy.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        // What keeps coming up is counted, not stored, so it lives behind its own door.
        LumiCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (language == Language.ARABIC) "اللي بيتكرر" else "What keeps coming up",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                LumiTextButton(
                    text = if (language == Language.ARABIC) "افتحي" else "Open",
                    onClick = onOpenInsights
                )
            }
        }
        if (records.isEmpty()) {
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(copy.empty, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = copy.emptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            records.groupBy { it.type }.forEach { (type, group) ->
                Text(
                    text = copy.typeLabels[type] ?: type.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                group.forEach { record ->
                    LumiCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(record.label, style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = sourceLabel(record.source, copy),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (record.sensitivity == MemorySensitivity.SAFETY) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = copy.safetyNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            androidx.compose.material3.TextButton(
                                onClick = { onDelete(record.id) },
                                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) { Text(copy.delete) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            LumiPrimaryButton(
                text = copy.clearAll,
                onClick = { confirmClear = true },
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(copy.clearTitle) },
            text = { Text(copy.clearBody) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearAll()
                }) { Text(copy.confirmClear, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(copy.cancel) }
            }
        )
    }
}

/**
 * The card that asks before anything is stored: the exact words, where they came from, and a
 * plainer warning when the fact came out of a safety turn. A dismiss stores nothing and Lumi
 * does not ask again.
 */
@Composable
fun MemoryConfirmCard(
    draft: MemoryDraft,
    language: Language,
    onKeep: () -> Unit,
    onDismiss: () -> Unit
) {
    val copy = copyFor(language)
    val keepLabel = if (language == Language.ARABIC) "احفظيها" else "Keep it"
    val dismissLabel = if (language == Language.ARABIC) "لا، شكرًا" else "No, thanks"
    val heading = if (language == Language.ARABIC) "أحفظ ده؟" else "Save this?"
    LumiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(draft.label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = sourceLabel(draft.source, copy),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (draft.sensitivity == MemorySensitivity.SAFETY || draft.needsPlainWarning) {
                Text(
                    text = copy.safetyNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LumiPrimaryButton(text = keepLabel, onClick = onKeep, modifier = Modifier.weight(1f))
                LumiSecondaryButton(
                    text = dismissLabel,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** Render entry point: real records, no view model, so a screenshot test can draw the screen. */
@Composable
fun MemoryPreview(records: List<MemoryRecord>, language: Language) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        MemoryContent(
            records = records,
            language = language,
            onBack = {},
            onDelete = {},
            onClearAll = {}
        )
    }
}
