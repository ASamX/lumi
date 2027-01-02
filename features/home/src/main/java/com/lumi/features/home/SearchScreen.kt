package com.lumi.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.Language
import com.lumi.domain.search.SearchHit
import com.lumi.domain.search.SearchKind
import com.lumi.domain.search.SearchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchState(
    val language: Language = Language.ARABIC,
    val query: String = "",
    val results: List<SearchHit> = emptyList(),
    /** Whether the search box may look inside her journal. Off unless she turns it on. */
    val journalIncluded: Boolean = false,
    /** The last few queries, so she can pick one back up. Queries only, never a result. */
    val recent: List<String> = emptyList(),
    /** The lock hides the list too: a remembered query can name a symptom or a person. */
    val historyVisible: Boolean = true
) {
    val tooShort: Boolean get() = query.trim().length in 1..1
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val search: SearchRepository,
    private val preferences: com.lumi.domain.repository.PreferencesRepository,
    private val session: AppLockSession
) : ViewModel() {

    private val query = MutableStateFlow("")

    // The decision is made once, by the lock rule, and the search is re-run when it changes: a
    // journal hit that was on screen when she turned the toggle off, or when the lock closed, does
    // not stay there.
    private val journalAllowed = kotlinx.coroutines.flow.combine(
        preferences.observe(),
        preferences.observeAppLock(),
        session.unlocked
    ) { prefs, lock, unlocked ->
        com.lumi.domain.lock.AppLockRules.searchIncludesJournal(prefs.searchIncludesJournal, lock, unlocked)
    }

    private val results = kotlinx.coroutines.flow.combine(query, journalAllowed) { text, includeJournal ->
        text to includeJournal
    }.flatMapLatest { (text, includeJournal) -> search.search(text, includeJournal) }

    private val historyVisible = kotlinx.coroutines.flow.combine(
        preferences.observeAppLock(),
        session.unlocked
    ) { lock, unlocked -> com.lumi.domain.lock.AppLockRules.searchHistoryVisible(lock, unlocked) }

    val state: StateFlow<SearchState> = combine(
        preferences.observe(),
        query,
        results,
        historyVisible
    ) { prefs, text, hits, visible ->
        SearchState(
            language = prefs.language,
            query = text,
            results = hits,
            journalIncluded = prefs.searchIncludesJournal,
            recent = if (visible) prefs.searchHistory else emptyList(),
            historyVisible = visible
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchState())

    fun setQuery(text: String) {
        query.value = text
    }

    fun setJournalIncluded(enabled: Boolean) {
        viewModelScope.launch { preferences.setSearchIncludesJournal(enabled) }
    }

    /**
     * Keep the query, not what it found. A recent search is a word she typed; a recent result could
     * be a line of her journal, and the journal does not go on a list like this.
     */
    fun rememberQuery(text: String, fromJournal: Boolean = false) {
        // The rule lives in the domain, where it is tested: a query that found a journal line is
        // never remembered, and nothing shorter than a real search is either.
        val current = state.value.recent
        val next = com.lumi.domain.search.SearchHistory.remember(current, text, fromJournal)
        if (next == current) return
        viewModelScope.launch { preferences.setSearchHistory(next) }
    }

    fun clearHistory() {
        viewModelScope.launch { preferences.setSearchHistory(emptyList()) }
    }
}

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SearchBody(
        state = state,
        onBack = onBack,
        onQuery = viewModel::setQuery,
        onJournalIncluded = viewModel::setJournalIncluded,
        onRemember = viewModel::rememberQuery,
        onClearHistory = viewModel::clearHistory,
        onOpen = { hit ->
            when (hit.kind) {
                SearchKind.RECIPE, SearchKind.INGREDIENT -> onOpenRecipe(hit.targetId)
                SearchKind.ARTICLE -> onOpenArticle(hit.targetId)
                else -> Unit
            }
        }
    )
}

/** Renders the search screen from a fixed state, for screenshots and previews. */
@Composable
fun SearchPreview(state: SearchState) {
    SearchBody(
        state = state,
        onBack = {},
        onQuery = {},
        onJournalIncluded = {},
        onRemember = { _, _ -> },
        onClearHistory = {},
        onOpen = {}
    )
}

@Composable
private fun SearchBody(
    state: SearchState,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onJournalIncluded: (Boolean) -> Unit,
    onOpen: (SearchHit) -> Unit,
    onRemember: (String, Boolean) -> Unit = { _, _ -> },
    onClearHistory: () -> Unit = {}
) {
    val strings = LocalLumiStrings.current
    val arabic = state.language == Language.ARABIC
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = strings.backLabel, onClick = onBack)
        }
        Text(
            text = strings.searchTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = strings.searchIntro,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = state.query,
            onValueChange = onQuery,
            placeholder = { Text(strings.searchHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        )
        if (state.query.isBlank() && state.recent.isNotEmpty() && state.historyVisible) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (arabic) "آخر ما دوّرتي عليه" else "Recent searches",
                    style = MaterialTheme.typography.labelLarge
                )
                LumiTextButton(
                    text = if (arabic) "امسحيهم" else "Clear them",
                    onClick = onClearHistory
                )
            }
            // A word she typed, offered back. Never a result and never a line of her journal.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.recent.take(4).forEach { query ->
                    com.lumi.core.designsystem.component.SelectChip(
                        text = query,
                        selected = false,
                        onClick = { onQuery(query) }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // The journal is the one thing in this app that never leaves the phone, so it is also the
        // one thing the search box does not touch unless she says so. Off by default, and the line
        // under it says what turning it on means.
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (arabic) "دوّري في اليوميات كمان" else "Search the journal too",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = if (arabic) {
                        "مقفول: البحث مش بيدخل في اليوميات. لو فتحتيه، البحث بيلاقي كلامك كمان، على التليفون بس."
                    } else {
                        "Off: the search box stays out of your journal. Turn it on and it finds your words too, on this phone only."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = state.journalIncluded, onCheckedChange = onJournalIncluded)
        }
        Spacer(Modifier.height(12.dp))

        when {
            state.query.isBlank() -> Text(
                text = strings.searchStart,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            state.results.isEmpty() -> Text(
                text = strings.searchNothing,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> state.results.forEach { hit ->
                LumiCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hit.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = hit.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (hit.kind != SearchKind.JOURNAL && hit.kind != SearchKind.ACTIVITY) {
                                LumiTextButton(
                                    text = strings.searchOpen,
                                    onClick = {
                                        // The word she typed is what is kept, never the result, and
                                        // never a word that only found a journal line.
                                        onRemember(state.query, hit.kind == SearchKind.JOURNAL)
                                        onOpen(hit)
                                    }
                                )
                            }
                        }
                        if (hit.privateToPhone) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.searchJournalStays,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
