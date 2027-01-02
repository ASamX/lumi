package com.lumi.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.education.Article
import com.lumi.domain.education.ArticleCategory
import com.lumi.domain.education.EducationRepository
import com.lumi.domain.model.Language
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class LibraryState(
    val language: Language = Language.ARABIC,
    val articles: List<Article> = emptyList(),
    /** Null means "all shelves"; otherwise only that shelf is shown. */
    val shelf: ArticleCategory? = null
) {
    val visible: List<Article> get() = shelf?.let { s -> articles.filter { it.category == s } } ?: articles
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val education: EducationRepository,
    private val preferences: com.lumi.domain.repository.PreferencesRepository
) : ViewModel() {

    private val shelf = MutableStateFlow<ArticleCategory?>(null)

    val state: StateFlow<LibraryState> = combine(
        preferences.observe(),
        shelf
    ) { prefs, currentShelf ->
        LibraryState(
            language = prefs.language,
            articles = education.articles(),
            shelf = currentShelf
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryState())

    fun pick(value: ArticleCategory?) {
        shelf.value = value
    }
}

@Composable
fun LibraryScreen(
    onBack: () -> Unit,
    onOpenArticle: (String) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LibraryBody(
        state = state,
        onBack = onBack,
        onPick = viewModel::pick,
        onOpenArticle = onOpenArticle
    )
}

/** Renders the library from a fixed state, for screenshots and previews. */
@Composable
fun LibraryPreview(state: LibraryState) {
    LibraryBody(state = state, onBack = {}, onPick = {}, onOpenArticle = {})
}

@Composable
private fun LibraryBody(
    state: LibraryState,
    onBack: () -> Unit,
    onPick: (ArticleCategory?) -> Unit,
    onOpenArticle: (String) -> Unit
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
            Spacer(Modifier.padding(4.dp))
        }
        Text(
            text = strings.libraryTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = strings.libraryIntro,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectChip(
                text = strings.libraryAll,
                selected = state.shelf == null,
                onClick = { onPick(null) }
            )
            ArticleCategory.entries.take(3).forEach { category ->
                SelectChip(
                    text = categoryLabel(category, arabic),
                    selected = state.shelf == category,
                    onClick = { onPick(category) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArticleCategory.entries.drop(3).forEach { category ->
                SelectChip(
                    text = categoryLabel(category, arabic),
                    selected = state.shelf == category,
                    onClick = { onPick(category) }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        state.visible.forEach { article ->
            LumiCard(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Column {
                    Text(
                        text = article.title(arabic),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.libraryReviewed(formatReviewed(article.reviewedOn, arabic)) +
                            " · " + strings.librarySource(article.sourceName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LumiTextButton(
                        text = strings.libraryRead,
                        onClick = { onOpenArticle(article.id) }
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

/** Screen 27, one article: the words, the date it was checked, and where it came from. */
@Composable
fun LibraryArticleScreen(
    articleId: String,
    onBack: () -> Unit,
    viewModel: LibraryArticleViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(articleId) { viewModel.load(articleId) }
    LibraryArticleBody(article = state.article, language = state.language, onBack = onBack)
}

data class LibraryArticleState(
    val language: Language = Language.ARABIC,
    val article: Article? = null
)

@HiltViewModel
class LibraryArticleViewModel @Inject constructor(
    private val education: EducationRepository,
    private val preferences: com.lumi.domain.repository.PreferencesRepository
) : ViewModel() {
    private val loaded = MutableStateFlow<Article?>(null)

    val state: StateFlow<LibraryArticleState> = combine(
        preferences.observe(),
        loaded
    ) { prefs, article ->
        LibraryArticleState(language = prefs.language, article = article)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryArticleState())

    fun load(id: String) {
        loaded.value = education.article(id)
    }
}

@Composable
fun LibraryArticleBody(
    article: Article?,
    language: Language,
    onBack: () -> Unit = {}
) {
    val strings = LocalLumiStrings.current
    val arabic = language == Language.ARABIC
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        LumiTextButton(text = strings.backLabel, onClick = onBack)
        if (article == null) {
            Text(strings.libraryMissing, style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = article.title(arabic),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = strings.libraryReviewed(formatReviewed(article.reviewedOn, arabic)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        article.paragraphs(arabic).forEach { paragraph ->
            Text(
                text = paragraph,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        LumiCard {
            Column {
                Text(
                    text = strings.librarySource(article.sourceName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                LumiTextButton(
                    text = strings.libraryOpenSource,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(article.sourceUrl)
                                )
                            )
                        }
                    }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun formatReviewed(date: java.time.LocalDate, arabic: Boolean): String {
    val locale = if (arabic) Locale("ar", "EG") else Locale.ENGLISH
    return DateTimeFormatter.ofPattern("d MMMM yyyy", locale).format(date)
}

private fun categoryLabel(category: ArticleCategory, arabic: Boolean): String = when (category) {
    ArticleCategory.PMS -> if (arabic) "قبل الدورة" else "PMS"
    ArticleCategory.CYCLE_BASICS -> if (arabic) "أساسيات الدورة" else "Cycle basics"
    ArticleCategory.SLEEP -> if (arabic) "النوم" else "Sleep"
    ArticleCategory.NUTRITION -> if (arabic) "الأكل" else "Nutrition"
    ArticleCategory.EMOTIONAL -> if (arabic) "المزاج" else "Emotional"
    ArticleCategory.SEEK_HELP -> if (arabic) "دكتورة إمتى" else "See a doctor"
}
