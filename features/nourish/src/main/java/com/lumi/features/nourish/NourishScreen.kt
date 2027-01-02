package com.lumi.features.nourish

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.Language
import com.lumi.domain.model.Diet
import com.lumi.domain.model.DietEngine
import com.lumi.domain.model.Recipe
import com.lumi.domain.model.RecipeCategory
import com.lumi.domain.model.RecipeSelection
import com.lumi.domain.model.SelectionFilters
import com.lumi.domain.repository.NourishRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Which shelf she is looking at. */
enum class NourishFilter { ALL, QUICK, FAVOURITES }

data class NourishUiState(
    val language: Language = Language.ENGLISH,
    val query: String = "",
    val filter: NourishFilter = NourishFilter.ALL,
    val favourites: Set<String> = emptySet(),
    /** Recipes she said she does not like: shown, marked, and sorted last. */
    val disliked: Set<String> = emptySet(),
    /** Everything she is allowed to see, after her allergies and her diet. */
    val allowed: List<Recipe> = emptyList(),
    /** What the screen shows right now: allowed, then searched, then filtered. */
    val visible: List<Recipe> = emptyList(),
    val today: Recipe? = null,
    /** Allergies she typed that Lumi cannot check against a recipe, so the screen says so. */
    val uncheckedAllergies: List<String> = emptyList(),
    /** The discovery filters: what she feels like right now, one tap each. */
    val temperature: com.lumi.domain.model.Temperature? = null,
    val maxMinutes: Int? = null,
    val usePantry: Boolean = false,
    val noCaffeine: Boolean = false,
    val withoutDisliked: Boolean = false,
    /** True when she has anything in her pantry, so the "what I have" chip is worth showing. */
    val hasPantry: Boolean = false,
    /** True when any disliked item maps to an ingredient, so that chip is worth showing. */
    val canAvoidDisliked: Boolean = false,
    /** The one-tap answer: the easiest thing she can make right now. */
    val easiest: Recipe? = null
) {
    fun shelf(category: RecipeCategory): List<Recipe> = visible.filter { it.category == category }
}

/**
 * Screen 11: the Nourish home.
 *
 * Everything on it comes through the same two gates: her allergies and her diet. Nothing is
 * suggested that she cannot eat, and nothing is suggested that the filter has not seen.
 */
@HiltViewModel
class NourishViewModel @Inject constructor(
    private val nourish: NourishRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(NourishFilter.ALL)

    /** The discovery chips, in one place so the combine stays readable. */
    private data class Discovery(
        val temperature: com.lumi.domain.model.Temperature? = null,
        val maxMinutes: Int? = null,
        val usePantry: Boolean = false,
        val noCaffeine: Boolean = false,
        val withoutDisliked: Boolean = false
    )

    private val discovery = MutableStateFlow(Discovery())

    private val base = combine(
        preferencesRepository.observe(),
        query,
        filter,
        discovery
    ) { prefs, text, currentFilter, chips ->
        val profile = com.lumi.domain.model.AllergyProfile.from(prefs.allergies)
        val diets = prefs.dietary.mapNotNull { Diet.fromId(it) ?: Diet.fromText(it) }.toSet()
        // What she has, and the ingredients she said she does not like, mapped to the ingredient
        // list the recipes are written against. A name that does not match is simply not used.
        val pantry = prefs.pantry.mapNotNull { name ->
            runCatching { com.lumi.domain.model.IngredientId.valueOf(name) }.getOrNull()
        }.toSet()
        val dislikedIngredients = prefs.dislikedIds.mapNotNull { id ->
            val item = nourish.library().firstOrNull { it.id == id } ?: return@mapNotNull null
            com.lumi.domain.model.IngredientId.entries.firstOrNull {
                it.nameEn.equals(item.nameEn, ignoreCase = true) ||
                    it.nameAr == item.nameAr
            }
        }.toSet()
        val filters = SelectionFilters(
            query = text,
            onlyQuick = currentFilter == NourishFilter.QUICK,
            onlySaved = currentFilter == NourishFilter.FAVOURITES,
            temperature = chips.temperature,
            maxMinutes = chips.maxMinutes,
            available = if (chips.usePantry) pantry else emptySet(),
            noCaffeine = chips.noCaffeine,
            withoutIngredients = if (chips.withoutDisliked) dislikedIngredients else emptySet()
        )
        val allowed = nourish.recipes(prefs)
        val filtered = RecipeSelection.visible(
            recipes = allowed,
            profile = profile,
            diets = diets,
            filters = filters,
            favourites = prefs.favouriteRecipes,
            disliked = prefs.dislikedIds
        )
        val today = RecipeSelection.suggestForToday(
            recipes = allowed,
            profile = profile,
            diets = diets,
            disliked = prefs.dislikedIds
        )
        NourishUiState(
            language = prefs.language,
            query = text,
            filter = currentFilter,
            temperature = chips.temperature,
            maxMinutes = chips.maxMinutes,
            usePantry = chips.usePantry,
            noCaffeine = chips.noCaffeine,
            withoutDisliked = chips.withoutDisliked,
            hasPantry = pantry.isNotEmpty(),
            canAvoidDisliked = dislikedIngredients.isNotEmpty(),
            easiest = RecipeSelection.easiest(
                recipes = allowed,
                profile = profile,
                diets = diets,
                disliked = prefs.dislikedIds,
                available = if (chips.usePantry) pantry else emptySet(),
                noCaffeine = chips.noCaffeine
            ),
            favourites = prefs.favouriteRecipes,
            disliked = prefs.dislikedIds,
            allowed = allowed,
            visible = filtered,
            today = today,
            uncheckedAllergies = DietEngine.unchecked(profile)
        )
    }

    val state: StateFlow<NourishUiState> = base.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        NourishUiState()
    )

    fun setQuery(text: String) = query.update { text }

    fun setFilter(value: NourishFilter) = filter.update { value }

    /** Tapping the chip that is already on turns it off: every one of these is optional. */
    fun toggleTemperature(value: com.lumi.domain.model.Temperature) =
        discovery.update { it.copy(temperature = if (it.temperature == value) null else value) }

    fun toggleMaxMinutes(value: Int) =
        discovery.update { it.copy(maxMinutes = if (it.maxMinutes == value) null else value) }

    fun togglePantry() = discovery.update { it.copy(usePantry = !it.usePantry) }

    fun toggleNoCaffeine() = discovery.update { it.copy(noCaffeine = !it.noCaffeine) }

    fun toggleWithoutDisliked() =
        discovery.update { it.copy(withoutDisliked = !it.withoutDisliked) }

    fun toggleFavourite(id: String) {
        val current = state.value.favourites
        val next = if (id in current) current - id else current + id
        viewModelScope.launch { preferencesRepository.setFavouriteRecipes(next) }
    }
}

@Composable
fun NourishScreen(
    onOpenRecipe: (String) -> Unit = {},
    onOpenKitchen: () -> Unit = {},
    onOpenShoppingList: () -> Unit = {},
    viewModel: NourishViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NourishBody(
        state = state,
        onQuery = viewModel::setQuery,
        onFilter = viewModel::setFilter,
        onFavourite = viewModel::toggleFavourite,
        onOpenRecipe = onOpenRecipe,
        onOpenKitchen = onOpenKitchen,
        onOpenShoppingList = onOpenShoppingList,
        onTemperature = viewModel::toggleTemperature,
        onMaxMinutes = viewModel::toggleMaxMinutes,
        onPantry = viewModel::togglePantry,
        onNoCaffeine = viewModel::toggleNoCaffeine,
        onWithoutDisliked = viewModel::toggleWithoutDisliked
    )
}

/** Renders the screen from a fixed state, for screenshots and previews. */
@Composable
fun NourishPreview(
    state: NourishUiState,
    onOpenKitchen: () -> Unit = {},
    onOpenShoppingList: () -> Unit = {}
) {
    NourishBody(
        state = state,
        onQuery = {},
        onFilter = {},
        onFavourite = {},
        onOpenRecipe = {},
        onOpenKitchen = onOpenKitchen,
        onOpenShoppingList = onOpenShoppingList
    )
}

@Composable
private fun NourishBody(
    state: NourishUiState,
    onQuery: (String) -> Unit,
    onFilter: (NourishFilter) -> Unit,
    onFavourite: (String) -> Unit,
    onOpenRecipe: (String) -> Unit,
    onOpenKitchen: () -> Unit,
    onOpenShoppingList: () -> Unit,
    onTemperature: (com.lumi.domain.model.Temperature) -> Unit = {},
    onMaxMinutes: (Int) -> Unit = {},
    onPantry: () -> Unit = {},
    onNoCaffeine: () -> Unit = {},
    onWithoutDisliked: () -> Unit = {}
) {
    val strings = LocalLumiStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 96.dp)
    ) {
        item {
            Text(
                text = strings.tabNourish,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = onQuery,
                placeholder = { Text(strings.nourishSearch) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.filter == NourishFilter.ALL,
                    onClick = { onFilter(NourishFilter.ALL) },
                    label = { Text(strings.nourishFilterAll) }
                )
                FilterChip(
                    selected = state.filter == NourishFilter.QUICK,
                    onClick = { onFilter(NourishFilter.QUICK) },
                    label = { Text(strings.nourishFilterQuick) }
                )
                FilterChip(
                    selected = state.filter == NourishFilter.FAVOURITES,
                    onClick = { onFilter(NourishFilter.FAVOURITES) },
                    label = { Text(strings.nourishFilterFavourites) }
                )
            }
            Spacer(Modifier.height(8.dp))
            // What she feels like right now. Each chip is a tap on, a tap off, and the same two
            // gates still run first: nothing here can bring back a recipe her allergies removed.
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val arabic = state.language == Language.ARABIC
                FilterChip(
                    selected = state.temperature == com.lumi.domain.model.Temperature.HOT,
                    onClick = { onTemperature(com.lumi.domain.model.Temperature.HOT) },
                    label = { Text(if (arabic) "سخن" else "Hot") }
                )
                FilterChip(
                    selected = state.temperature == com.lumi.domain.model.Temperature.COLD,
                    onClick = { onTemperature(com.lumi.domain.model.Temperature.COLD) },
                    label = { Text(if (arabic) "بارد" else "Cold") }
                )
                FilterChip(
                    selected = state.maxMinutes == 15,
                    onClick = { onMaxMinutes(15) },
                    label = { Text(if (arabic) "١٥ دقيقة" else "15 min") }
                )
                FilterChip(
                    selected = state.maxMinutes == 30,
                    onClick = { onMaxMinutes(30) },
                    label = { Text(if (arabic) "٣٠ دقيقة" else "30 min") }
                )
                if (state.hasPantry) {
                    FilterChip(
                        selected = state.usePantry,
                        onClick = onPantry,
                        label = { Text(if (arabic) "من اللي عندي" else "What I have") }
                    )
                }
                FilterChip(
                    selected = state.noCaffeine,
                    onClick = onNoCaffeine,
                    label = { Text(if (arabic) "بدون كافيين" else "No caffeine") }
                )
                if (state.canAvoidDisliked) {
                    FilterChip(
                        selected = state.withoutDisliked,
                        onClick = onWithoutDisliked,
                        label = { Text(if (arabic) "من غير اللي مش بحبه" else "Without what I dislike") }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            // One tap, one answer: the quickest thing she can actually make right now.
            state.easiest?.let { easy ->
                com.lumi.core.designsystem.component.LumiSecondaryButton(
                    text = if (state.language == Language.ARABIC) {
                        "وريني حاجة سهلة"
                    } else {
                        "Show me something easy"
                    },
                    onClick = { onOpenRecipe(easy.id) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (state.language == Language.ARABIC) {
                        val minutes = if (easy.totalMinutes == 1) "دقيقة واحدة" else "${easy.totalMinutes} دقيقة"
                        "أسهل حاجة دلوقتي: ${easy.titleAr} · $minutes"
                    } else {
                        val minutes = if (easy.totalMinutes == 1) "1 minute" else "${easy.totalMinutes} minutes"
                        "Easiest right now: ${easy.titleEn} · $minutes"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = strings.kitchenTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.kitchenBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LumiTextButton(text = strings.nourishOpen, onClick = onOpenKitchen)
                }
            }
            Spacer(Modifier.height(12.dp))
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = strings.shoppingTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    LumiTextButton(text = strings.nourishOpen, onClick = onOpenShoppingList)
                }
            }
        }

        // Anything she typed that the ten-allergen list cannot cover is said here, not hidden.
        if (state.uncheckedAllergies.isNotEmpty()) {
            item {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = strings.nourishUncheckedAllergies(state.uncheckedAllergies.joinToString(", ")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val today = state.today
        if (today != null && state.query.isBlank() && state.filter == NourishFilter.ALL) {
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.nourishToday,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                RecipeCard(
                    recipe = today,
                    state = state,
                    saved = today.id in state.favourites,
                    onOpen = { onOpenRecipe(today.id) },
                    onFavourite = { onFavourite(today.id) }
                )
            }
        }

        if (state.visible.isEmpty()) {
            item {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = strings.nourishNoResults,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        RecipeCategory.entries.forEach { category ->
            val shelf = state.shelf(category)
            if (shelf.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = categoryLabel(category, state.language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 20.dp)
                    ) {
                        items(shelf, key = { it.id }) { recipe ->
                            RecipeCard(
                                recipe = recipe,
                                state = state,
                                saved = recipe.id in state.favourites,
                                onOpen = { onOpenRecipe(recipe.id) },
                                onFavourite = { onFavourite(recipe.id) },
                                compact = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeCard(
    recipe: Recipe,
    state: NourishUiState,
    saved: Boolean,
    onOpen: () -> Unit,
    onFavourite: () -> Unit,
    compact: Boolean = false
) {
    val strings = LocalLumiStrings.current
    LumiCard(modifier = if (compact) Modifier.width(240.dp) else Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = recipe.title(state.language),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = recipe.why(state.language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            // Why the card is marked: a dislike, or an ingredient that may be there. A mark
            // without a reason is a mystery, and guessing is what an allergy app must not ask.
            com.lumi.domain.model.RecipeFlags
                .reasons(recipe, disliked = recipe.id in state.disliked, language = state.language)
                .forEach { reason ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${recipe.totalMinutes} ${strings.nourishMinutes}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(12.dp))
                LumiTextButton(
                    text = if (saved) strings.nourishSaved else strings.nourishSave,
                    onClick = onFavourite
                )
                Spacer(Modifier.width(4.dp))
                LumiTextButton(text = strings.nourishOpen, onClick = onOpen)
            }
        }
    }
}

private fun categoryLabel(category: RecipeCategory, language: Language): String {
    val en = when (category) {
        RecipeCategory.DRINK -> "Drinks"
        RecipeCategory.BREAKFAST -> "Breakfast"
        RecipeCategory.SNACK -> "Snacks"
        RecipeCategory.MAIN -> "Food"
        RecipeCategory.DESSERT -> "Desserts"
    }
    if (language != Language.ARABIC) return en
    return when (category) {
        RecipeCategory.DRINK -> "مشروبات"
        RecipeCategory.BREAKFAST -> "فطار"
        RecipeCategory.SNACK -> "سناكس"
        RecipeCategory.MAIN -> "أكل"
        RecipeCategory.DESSERT -> "حلو"
    }
}
