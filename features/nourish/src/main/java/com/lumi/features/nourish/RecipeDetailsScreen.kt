package com.lumi.features.nourish

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.Allergen
import com.lumi.domain.model.AllergyProfile
import com.lumi.domain.model.Diet
import com.lumi.domain.model.DietEngine
import com.lumi.domain.model.Language
import com.lumi.domain.model.Recipe
import com.lumi.domain.repository.NourishRepository
import com.lumi.domain.repository.PreferencesRepository
import com.lumi.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecipeDetailsState(
    val language: Language = Language.ENGLISH,
    val recipe: Recipe? = null,
    val saved: Boolean = false,
    /** Substitutions that do not introduce one of her allergens. */
    val substitutions: List<String> = emptyList(),
    val contains: Set<Allergen> = emptySet(),
    val mayContain: Set<Allergen> = emptySet(),
    val cooking: Boolean = false,
    val step: Int = 0,
    val keepAwake: Boolean = false,
    val addedToList: Boolean = false
)

@HiltViewModel
class RecipeDetailsViewModel @Inject constructor(
    private val nourish: NourishRepository,
    private val preferencesRepository: PreferencesRepository,
    private val shoppingList: ShoppingListRepository
) : ViewModel() {

    private val recipeId = MutableStateFlow<String?>(null)
    private val cooking = MutableStateFlow(false)
    private val step = MutableStateFlow(0)
    private val keepAwake = MutableStateFlow(false)
    private val added = MutableStateFlow(false)

    fun load(id: String) {
        recipeId.value = id
    }

    val state: StateFlow<RecipeDetailsState> = combine(
        preferencesRepository.observe(),
        recipeId,
        cooking,
        step,
        keepAwake,
        added
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as com.lumi.domain.model.UserPreferences
        val id = values[1] as String?
        val isCooking = values[2] as Boolean
        val currentStep = values[3] as Int
        val awake = values[4] as Boolean
        val wasAdded = values[5] as Boolean

        val profile = AllergyProfile.from(prefs.allergies)
        val diets = prefs.dietary.mapNotNull { Diet.fromId(it) ?: Diet.fromText(it) }.toSet()
        val recipe = id?.let { nourish.recipe(it, prefs) }
        RecipeDetailsState(
            language = prefs.language,
            recipe = recipe,
            saved = recipe != null && recipe.id in prefs.favouriteRecipes,
            substitutions = recipe?.substitutions
                ?.filter { DietEngine.substitutionAllowed(it, profile) }
                ?.map {
                    val ingredient = if (prefs.language == Language.ARABIC) {
                        it.forIngredient.nameAr
                    } else {
                        it.forIngredient.nameEn
                    }
                    "$ingredient: ${it.text(prefs.language)}"
                }
                .orEmpty(),
            contains = recipe?.contains.orEmpty(),
            mayContain = recipe?.mayContain.orEmpty(),
            cooking = isCooking,
            step = currentStep,
            keepAwake = awake,
            addedToList = wasAdded
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipeDetailsState())

    fun toggleSaved() {
        val recipe = state.value.recipe ?: return
        viewModelScope.launch {
            // Read the real set before writing, so saving one recipe never clears the others.
            val current = preferencesRepository.observe().first().favouriteRecipes
            val next = if (recipe.id in current) current - recipe.id else current + recipe.id
            preferencesRepository.setFavouriteRecipes(next)
        }
    }

    fun startCooking() {
        step.value = 0
        cooking.value = true
    }

    fun stopCooking() {
        cooking.value = false
        keepAwake.value = false
    }

    fun next(steps: Int) {
        if (step.value < steps - 1) step.value += 1
    }

    fun previous() {
        if (step.value > 0) step.value -= 1
    }

    fun setKeepAwake(value: Boolean) {
        keepAwake.value = value
    }

    fun addToShoppingList() {
        val recipe = state.value.recipe ?: return
        viewModelScope.launch {
            shoppingList.addFrom(recipe)
            added.value = true
        }
    }
}

@Composable
fun RecipeDetailsScreen(
    recipeId: String,
    onBack: () -> Unit,
    viewModel: RecipeDetailsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(recipeId) { viewModel.load(recipeId) }
    RecipeDetailsBody(
        state = state,
        onBack = onBack,
        onSave = viewModel::toggleSaved,
        onCook = viewModel::startCooking,
        onStopCooking = viewModel::stopCooking,
        onNext = { viewModel.next(state.recipe?.steps(state.language)?.size ?: 0) },
        onPrevious = viewModel::previous,
        onKeepAwake = viewModel::setKeepAwake,
        onAddToList = viewModel::addToShoppingList
    )
}

/** Renders the screen from a fixed state, for screenshots and previews. */
@Composable
fun RecipeDetailsPreview(state: RecipeDetailsState) {
    RecipeDetailsBody(
        state = state,
        onBack = {},
        onSave = {},
        onCook = {},
        onStopCooking = {},
        onNext = {},
        onPrevious = {},
        onKeepAwake = {},
        onAddToList = {}
    )
}

@Composable
private fun RecipeDetailsBody(
    state: RecipeDetailsState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onCook: () -> Unit,
    onStopCooking: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onKeepAwake: (Boolean) -> Unit,
    onAddToList: () -> Unit
) {
    val strings = LocalLumiStrings.current
    val recipe = state.recipe
    val language = state.language
    val view = LocalView.current

    // Cooking mode keeps the screen on, and only when she asked for it.
    DisposableEffect(state.cooking, state.keepAwake) {
        view.keepScreenOn = state.cooking && state.keepAwake
        onDispose { view.keepScreenOn = false }
    }

    if (recipe == null) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            LumiTextButton(text = strings.backLabel, onClick = onBack)
            Spacer(Modifier.height(24.dp))
            Text(strings.nourishNoResults, style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    if (state.cooking) {
        CookingMode(
            recipe = recipe,
            state = state,
            onStop = onStopCooking,
            onNext = onNext,
            onPrevious = onPrevious,
            onKeepAwake = onKeepAwake
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        LumiTextButton(text = strings.backLabel, onClick = onBack)
        Spacer(Modifier.height(8.dp))
        Text(
            text = recipe.title(language),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = recipe.why(language),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "${recipe.totalMinutes} ${strings.nourishMinutes} · " +
                String.format(strings.recipeServings, recipe.servings),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Caffeine is a fact about the recipe, not an allergen, and it was declared in the data
        // without ever being shown. She can see it before she drinks it, especially in the evening.
        if (recipe.containsCaffeine) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (language == com.lumi.domain.model.Language.ARABIC) {
                    "فيه كافيين"
                } else {
                    "Has caffeine"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // The category, drawn quietly. Not a photograph of this dish: it says "a drink", not
        // "this is what yours will look like".
        Spacer(Modifier.height(14.dp))
        com.lumi.core.designsystem.component.RecipeIllustration(
            category = recipe.category,
            modifier = Modifier
                .fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
        )

        Spacer(Modifier.height(16.dp))
        LumiCard {
            Column {
                Text(
                    text = if (state.contains.isEmpty()) strings.recipeNoneOfThese else strings.recipeContains,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (state.contains.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.contains.joinToString(", ") {
                            if (language == Language.ARABIC) it.nameAr else it.nameEn
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (state.mayContain.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.recipeMayContain,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.mayContain.joinToString(", ") {
                            if (language == Language.ARABIC) it.nameAr else it.nameEn
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Section(strings.recipeIngredients)
        recipe.ingredients.forEach { ingredient ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ingredient.name(language),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ingredient.quantity(language) +
                        if (ingredient.optional) " · ${strings.recipeOptional}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.substitutions.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Section(strings.recipeSubstitutions)
            state.substitutions.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Section(strings.recipeSteps)
        recipe.steps(language).forEachIndexed { index, step ->
            Row(modifier = Modifier.padding(vertical = 5.dp)) {
                Text(
                    text = "${index + 1}.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        LumiPrimaryButton(
            text = strings.recipeStartCooking,
            onClick = onCook,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LumiSecondaryButton(
            text = if (state.addedToList) strings.recipeAddedToList else strings.recipeAddToList,
            onClick = onAddToList,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        LumiTextButton(
            text = if (state.saved) strings.nourishSaved else strings.nourishSave,
            onClick = onSave
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CookingMode(
    recipe: Recipe,
    state: RecipeDetailsState,
    onStop: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onKeepAwake: (Boolean) -> Unit
) {
    val strings = LocalLumiStrings.current
    val steps = recipe.steps(state.language)
    val index = state.step.coerceIn(0, (steps.size - 1).coerceAtLeast(0))

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = strings.backLabel, onClick = onStop)
            Spacer(Modifier.weight(1f))
            Text(
                text = String.format(strings.recipeStepOf, index + 1, steps.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = steps.getOrElse(index) { "" },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        // A timer on the step, because the moment a step says "ten minutes", her hands are busy and
        // her phone is on the counter. It is offered, never started on its own.
        StepTimer(step = steps.getOrElse(index) { "" }, language = state.language)
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = strings.recipeKeepAwake,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Switch(checked = state.keepAwake, onCheckedChange = onKeepAwake)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LumiSecondaryButton(
                text = strings.recipeBack,
                onClick = onPrevious,
                modifier = Modifier.weight(1f)
            )
            LumiPrimaryButton(
                text = strings.recipeNext,
                onClick = onNext,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Section(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

/**
 * A countdown for one step. The minutes it offers come from the step's own words when the step
 * names them, and it never starts by itself: a timer that starts on its own is a timer she has to
 * stop while holding a hot pan.
 */
@Composable
private fun StepTimer(step: String, language: Language) {
    val arabic = language == Language.ARABIC
    val suggested = remember(step) { minutesInStep(step) }
    var minutes by remember(step) { mutableStateOf(suggested ?: 5) }
    var remaining by remember(step) { mutableStateOf((suggested ?: 5) * 60) }
    var running by remember(step) { mutableStateOf(false) }

    LaunchedEffect(running, remaining) {
        if (!running) return@LaunchedEffect
        while (running && remaining > 0) {
            delay(1_000)
            remaining -= 1
        }
        if (remaining == 0) running = false
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 3, 5, 10).forEach { option ->
                com.lumi.core.designsystem.component.SelectChip(
                    text = if (arabic) "$option د" else "$option min",
                    selected = minutes == option,
                    onClick = {
                        minutes = option
                        remaining = option * 60
                        running = false
                    }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatClock(remaining),
                style = MaterialTheme.typography.headlineSmall,
                color = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.weight(1f))
            LumiSecondaryButton(
                text = when {
                    running -> if (arabic) "وقفي" else "Pause"
                    remaining == 0 -> if (arabic) "من الأول" else "Reset"
                    else -> if (arabic) "ابدأي" else "Start"
                },
                onClick = {
                    if (remaining == 0) remaining = minutes * 60
                    running = !running
                }
            )
        }
        if (suggested != null) {
            Text(
                text = if (arabic) {
                    "الخطوة دي فيها $suggested دقايق، فالعداد جاهز عليها."
                } else {
                    "This step says $suggested minutes, so the timer is set to that."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * The minutes a step names, in either language, or null when it names none.
 *
 * The library writes its times in words ("five minutes", "خمس دقايق"), so digits alone would find
 * almost nothing and the timer would sit there unset while the step told her to wait ten minutes.
 */
fun minutesInStep(step: String): Int? {
    Regex("""(\d{1,3})\s*(دقيق|دقايق|دقيقة|min)""", RegexOption.IGNORE_CASE).find(step)?.let { match ->
        match.groupValues[1].toIntOrNull()?.takeIf { it in 1..120 }?.let { return it }
    }
    val lower = step.lowercase()
    Regex("""\b([a-z]+)\s+minute""").find(lower)?.let { match ->
        WORD_NUMBERS[match.groupValues[1]]?.let { return it }
    }
    Regex("""(\S+)\s*(?:دقايق|دقيقة)""").find(step)?.let { match ->
        WORD_NUMBERS[match.groupValues[1].trim('.', '،', ',')]?.let { return it }
    }
    return null
}

private val WORD_NUMBERS = mapOf(
    "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6,
    "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "twelve" to 12,
    "fifteen" to 15, "twenty" to 20, "thirty" to 30,
    "دقيقة" to 1, "دقيقتين" to 2, "دقيقتان" to 2,
    "تلات" to 3, "ثلاث" to 3, "أربع" to 4, "اربع" to 4, "خمس" to 5, "ست" to 6,
    "سبع" to 7, "تمان" to 8, "تسع" to 9, "عشر" to 10, "خمستاشر" to 15, "عشرين" to 20
)

private fun formatClock(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "%d:%02d".format(safe / 60, safe % 60)
}
