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
import com.lumi.domain.model.Language
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Screen 19: the comfort kit.
 *
 * Her own list, in her own words, grouped by what it is for. It starts with suggestions she can
 * take or leave, and anything she adds stays exactly as she typed it. Removing an item asks first.
 */
enum class KitCategory(val key: String) {
    COMFORT("comfort"),
    NUTRITION("nutrition"),
    SLEEP("sleep"),
    MOVEMENT("movement"),
    RELAXATION("relaxation"),
    EMOTIONAL("emotional");

    companion object {
        fun fromKey(key: String): KitCategory? = entries.firstOrNull { it.key == key }
    }
}

private fun categoryLabel(category: KitCategory, arabic: Boolean): String = when (category) {
    KitCategory.COMFORT -> if (arabic) "راحة" else "Comfort"
    KitCategory.NUTRITION -> if (arabic) "أكل وشرب" else "Nutrition"
    KitCategory.SLEEP -> if (arabic) "نوم" else "Sleep"
    KitCategory.MOVEMENT -> if (arabic) "حركة" else "Movement"
    KitCategory.RELAXATION -> if (arabic) "هدوء" else "Relaxation"
    KitCategory.EMOTIONAL -> if (arabic) "دعم نفسي" else "Emotional support"
}

/** The suggestions the screen offers before she has added anything of her own. */
private val suggestions = listOf(
    KitCategory.COMFORT to ("كمادة دافية" to "A warm pad"),
    KitCategory.COMFORT to ("بطانية خفيفة" to "A light blanket"),
    KitCategory.NUTRITION to ("شاي ينسون" to "Anise tea"),
    KitCategory.NUTRITION to ("تمر" to "Dates"),
    KitCategory.SLEEP to ("ضوء واطي" to "Low light"),
    KitCategory.MOVEMENT to ("تمدد خمس دقايق" to "Five minutes of stretching"),
    KitCategory.RELAXATION to ("أغنية هادية" to "A calm song"),
    KitCategory.EMOTIONAL to ("مكالمة لحد قريب" to "A call with someone close")
)

@HiltViewModel
class ComfortKitViewModel @Inject constructor(
    private val preferences: PreferencesRepository
) : ViewModel() {

    private val _items = MutableStateFlow<Set<String>>(emptySet())
    val items: StateFlow<Set<String>> = _items.asStateFlow()

    val language: StateFlow<Language> = preferences.observe()
        .map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.lumi.core.common.AppLanguage.current)

    init {
        viewModelScope.launch {
            preferences.observe().collect { _items.value = it.comfortKit }
        }
    }

    fun add(category: KitCategory, label: String) {
        if (label.isBlank()) return
        val next = _items.value + (category.key + "|" + label.trim())
        _items.value = next
        viewModelScope.launch { preferences.setComfortKit(next) }
    }

    fun remove(entry: String) {
        val next = _items.value - entry
        _items.value = next
        viewModelScope.launch { preferences.setComfortKit(next) }
    }
}

@Composable
fun ComfortKitScreen(
    onBack: () -> Unit,
    viewModel: ComfortKitViewModel = hiltViewModel()
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    ComfortKitContent(
        items = items,
        language = language,
        onBack = onBack,
        onAdd = viewModel::add,
        onRemove = viewModel::remove
    )
}

@Composable
fun ComfortKitContent(
    items: Set<String>,
    language: Language,
    onBack: () -> Unit,
    onAdd: (KitCategory, String) -> Unit,
    onRemove: (String) -> Unit
) {
    val arabic = language == Language.ARABIC
    var adding by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var draftCategory by remember { mutableStateOf(KitCategory.COMFORT) }
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    var suggestionIndex by remember { mutableStateOf(0) }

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
            text = if (arabic) "صندوق راحتك" else "Your comfort kit",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (arabic) {
                "الحاجات اللي بتريحك إنتي. ضيفي اللي تحبيه، وامسحي اللي مش مناسب."
            } else {
                "The things that comfort you. Add what works and remove what doesn't."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val grouped = items.mapNotNull { entry ->
            val parts = entry.split("|", limit = 2)
            if (parts.size == 2) KitCategory.fromKey(parts[0])?.let { it to (entry to parts[1]) } else null
        }.groupBy({ it.first }, { it.second })

        if (items.isEmpty()) {
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (arabic) {
                        "صندوقك فاضي لسه. ضيفي أول حاجة، أو خدي من الاقتراحات تحت."
                    } else {
                        "Your kit is empty. Add the first thing, or take one of the suggestions below."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Only the categories she actually filled: six empty headings are noise, not a list.
        KitCategory.entries.filter { grouped[it].orEmpty().isNotEmpty() }.forEach { category ->
            val mine = grouped[category].orEmpty()
            Text(
                text = categoryLabel(category, arabic),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    mine.forEach { (entry, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { confirmRemove = entry },
                                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) { Text(if (arabic) "امسحي" else "Remove") }
                        }
                    }
                }
            }
        }

        if (adding) {
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (arabic) "ضيفي حاجة" else "Add something",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KitCategory.entries.take(3).forEach { category ->
                            SelectChip(
                                text = categoryLabel(category, arabic),
                                selected = draftCategory == category,
                                onClick = { draftCategory = category }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KitCategory.entries.drop(3).forEach { category ->
                            SelectChip(
                                text = categoryLabel(category, arabic),
                                selected = draftCategory == category,
                                onClick = { draftCategory = category }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text(if (arabic) "اسم الحاجة" else "What it is") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    LumiPrimaryButton(
                        text = if (arabic) "ضيفي" else "Add",
                        onClick = {
                            onAdd(draftCategory, draft)
                            draft = ""
                            adding = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            LumiPrimaryButton(
                text = if (arabic) "ضيفي حاجة للصندوق" else "Add something to the kit",
                onClick = { adding = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // One suggestion at a time. Eight options in a grid is a decision to make, and nobody
        // opens this screen looking for a decision. She sees one, takes it or asks for another.
        val suggestion = suggestions[suggestionIndex % suggestions.size]
        val suggestionLabel = if (arabic) suggestion.second.first else suggestion.second.second
        val alreadyIn = items.contains(suggestion.first.key + "|" + suggestionLabel)
        Text(
            text = if (arabic) "حاجة تقدري تجربيها" else "One thing you could try",
            style = MaterialTheme.typography.titleSmall
        )
        LumiCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = categoryLabel(suggestion.first, arabic),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = suggestionLabel,
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LumiPrimaryButton(
                        text = when {
                            alreadyIn && arabic -> "في الصندوق"
                            alreadyIn -> "In your kit"
                            arabic -> "ضيفيها"
                            else -> "Add it"
                        },
                        onClick = {
                            if (!alreadyIn) onAdd(suggestion.first, suggestionLabel)
                            suggestionIndex++
                        }
                    )
                    LumiTextButton(
                        text = if (arabic) "حاجة تانية" else "Something else",
                        onClick = { suggestionIndex++ }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    confirmRemove?.let { entry ->
        val label = entry.split("|", limit = 2).getOrNull(1).orEmpty()
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text(if (arabic) "تشيلي «$label»؟" else "Remove \"$label\"?") },
            text = { Text(if (arabic) "تقدري تضيفيه تاني في أي وقت." else "You can add it back any time.") },
            confirmButton = {
                TextButton(onClick = {
                    onRemove(entry)
                    confirmRemove = null
                }) { Text(if (arabic) "امسحي" else "Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = null }) { Text(if (arabic) "لأ" else "No") }
            }
        )
    }
}

/** Render entry point: a kit with a few things in it, no view model. */
@Composable
fun ComfortKitPreview(items: Set<String>, language: Language) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ComfortKitContent(items = items, language = language, onBack = {}, onAdd = { _, _ -> }, onRemove = {})
    }
}
