package com.lumi.features.nourish

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.lumi.domain.model.AllergyProfile
import com.lumi.domain.model.Diet
import com.lumi.domain.model.IngredientId
import com.lumi.domain.model.Language
import com.lumi.domain.model.Recipe
import com.lumi.domain.model.RecipeSelection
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

data class KitchenUiState(
    val language: Language = Language.ENGLISH,
    val pantry: Set<IngredientId> = emptySet(),
    val onlyQuick: Boolean = false,
    val results: List<Recipe> = emptyList(),
    val uses: Map<String, Int> = emptyMap()
)

/**
 * Screen 13: what can be made from what is already in the kitchen.
 *
 * The ranking counts how much of what she has a recipe uses. The allergy and diet engine runs
 * first, so a good match she cannot eat is never shown.
 */
@HiltViewModel
class KitchenAssistantViewModel @Inject constructor(
    private val nourish: NourishRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val onlyQuick = MutableStateFlow(false)

    val state: StateFlow<KitchenUiState> = combine(
        preferencesRepository.observe(),
        onlyQuick
    ) { prefs, quick ->
        val profile = AllergyProfile.from(prefs.allergies)
        val diets = prefs.dietary.mapNotNull { Diet.fromId(it) ?: Diet.fromText(it) }.toSet()
        val pantry = prefs.pantry.mapNotNull { name ->
            runCatching { IngredientId.valueOf(name) }.getOrNull()
        }.toSet()
        val recipes = nourish.recipes(prefs)
        val ranked = if (pantry.isEmpty()) {
            emptyList()
        } else {
            RecipeSelection.rankedByAvailable(recipes, profile, diets, pantry)
                .filter { !quick || it.totalMinutes in 1..RecipeSelection.QUICK_MINUTES }
        }
        KitchenUiState(
            language = prefs.language,
            pantry = pantry,
            onlyQuick = quick,
            results = ranked,
            uses = ranked.associate { it.id to it.uses(pantry) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KitchenUiState())

    fun toggleIngredient(id: IngredientId) {
        viewModelScope.launch {
            val current = state.value.pantry
            val next = if (id in current) current - id else current + id
            preferencesRepository.setPantry(next.map { it.name }.toSet())
        }
    }

    fun setOnlyQuick(value: Boolean) = onlyQuick.update { value }
}

@Composable
fun KitchenAssistantScreen(
    onBack: () -> Unit,
    onOpenRecipe: (String) -> Unit = {},
    viewModel: KitchenAssistantViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KitchenAssistantBody(
        state = state,
        onBack = onBack,
        onToggle = viewModel::toggleIngredient,
        onQuick = viewModel::setOnlyQuick,
        onOpenRecipe = onOpenRecipe
    )
}

@Composable
fun KitchenAssistantPreview(state: KitchenUiState) {
    KitchenAssistantBody(state = state, onBack = {}, onToggle = {}, onQuick = {}, onOpenRecipe = {})
}

@Composable
private fun KitchenAssistantBody(
    state: KitchenUiState,
    onBack: () -> Unit,
    onToggle: (IngredientId) -> Unit,
    onQuick: (Boolean) -> Unit,
    onOpenRecipe: (String) -> Unit
) {
    val strings = LocalLumiStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        LumiTextButton(text = strings.backLabel, onClick = onBack)
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.kitchenTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = strings.kitchenBody,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.onlyQuick,
                onClick = { onQuick(!state.onlyQuick) },
                label = { Text(strings.nourishFilterQuick) }
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = strings.kitchenHaveAtHome,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        val pantryOptions = listOf(
            IngredientId.MILK, IngredientId.EGG, IngredientId.CHEESE, IngredientId.YOGHURT,
            IngredientId.WHEAT_BREAD, IngredientId.PASTA, IngredientId.RICE, IngredientId.OATS,
            IngredientId.LENTILS, IngredientId.CHICKPEAS, IngredientId.FAVA, IngredientId.ALMONDS,
            IngredientId.TAHINI, IngredientId.HONEY, IngredientId.DATES, IngredientId.BANANA,
            IngredientId.APPLE, IngredientId.TOMATO, IngredientId.CUCUMBER, IngredientId.ONION,
            IngredientId.GARLIC, IngredientId.LEMON, IngredientId.POTATO, IngredientId.CARROT,
            IngredientId.SPINACH, IngredientId.CHICKEN, IngredientId.FISH, IngredientId.CHOCOLATE
        )
        pantryOptions.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { ingredient ->
                    FilterChip(
                        selected = ingredient in state.pantry,
                        onClick = { onToggle(ingredient) },
                        label = {
                            Text(
                                if (state.language == Language.ARABIC) ingredient.nameAr else ingredient.nameEn
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(16.dp))
        if (state.results.isEmpty()) {
            Text(
                text = if (state.pantry.isEmpty()) strings.kitchenPickSomething else strings.nourishNoResults,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            state.results.forEach { recipe ->
                LumiCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = recipe.title(state.language),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = String.format(
                                strings.kitchenUses,
                                state.uses[recipe.id] ?: 0,
                                recipe.ingredients.size
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        // The reasoning, in the open: which of her things this uses, and what it
                        // would still need. A ranking she cannot see is a ranking she cannot
                        // correct, and "3 of 7" alone tells her nothing she can act on.
                        val arabic = state.language == Language.ARABIC
                        val used = recipe.ingredients.filter { it.id in state.pantry }
                        val missing = recipe.ingredients.filter { it.id !in state.pantry && !it.optional }
                        if (used.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = (if (arabic) "عندك: " else "You have: ") +
                                    used.joinToString(", ") { if (arabic) it.id.nameAr else it.id.nameEn },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (missing.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = (if (arabic) "ناقص: " else "Still needs: ") +
                                    missing.joinToString(", ") { if (arabic) it.id.nameAr else it.id.nameEn },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LumiTextButton(
                            text = strings.nourishOpen,
                            onClick = { onOpenRecipe(recipe.id) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/** Render entry point: the ranked results alone, so the reasoning can be seen and checked. */
@Composable
fun KitchenResultsPreview(state: KitchenUiState) {
    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        val arabic = state.language == Language.ARABIC
        state.results.take(3).forEach { recipe ->
            LumiCard(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Column {
                    Text(
                        text = recipe.title(state.language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = String.format(
                            LocalLumiStrings.current.kitchenUses,
                            state.uses[recipe.id] ?: 0,
                            recipe.ingredients.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val used = recipe.ingredients.filter { it.id in state.pantry }
                    val missing = recipe.ingredients.filter { it.id !in state.pantry && !it.optional }
                    if (used.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = (if (arabic) "عندك: " else "You have: ") +
                                used.joinToString(", ") { if (arabic) it.id.nameAr else it.id.nameEn },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (missing.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = (if (arabic) "ناقص: " else "Still needs: ") +
                                missing.joinToString(", ") { if (arabic) it.id.nameAr else it.id.nameEn },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
