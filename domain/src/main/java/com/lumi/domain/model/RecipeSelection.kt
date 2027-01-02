package com.lumi.domain.model

import java.time.LocalDate

/** What she is looking for right now. Every field is optional. */
data class SelectionFilters(
    val query: String = "",
    val onlyQuick: Boolean = false,
    val onlySaved: Boolean = false,
    val kind: RecipeKind? = null,
    val temperature: Temperature? = null,
    val maxMinutes: Int? = null,
    val budget: Budget? = null,
    /** What she has at home, for the kitchen assistant. */
    val available: Set<IngredientId> = emptySet(),
    /** Real caffeine, not a guess: the flag the recipe carries for what it actually contains. */
    val noCaffeine: Boolean = false,
    /** Ingredients she said she does not like: a recipe that certainly contains one is left out. */
    val withoutIngredients: Set<IngredientId> = emptySet()
)

enum class RecipeKind { DRINK, FOOD }

fun Recipe.kind(): RecipeKind =
    if (category == RecipeCategory.DRINK) RecipeKind.DRINK else RecipeKind.FOOD

/**
 * Choosing what to put in front of her.
 *
 * Two rules, and they are not negotiable: the allergy and diet engine runs first, on everything,
 * and a filter that removes everything returns an empty list. It never falls back to the
 * unfiltered library, because a silent fallback is how an allergen gets served.
 */
object RecipeSelection {

    const val QUICK_MINUTES = 15

    fun visible(
        recipes: List<Recipe>,
        profile: AllergyProfile,
        diets: Set<Diet>,
        filters: SelectionFilters,
        favourites: Set<String>,
        disliked: Set<String> = emptySet()
    ): List<Recipe> {
        val allowed = recipes.filter { DietEngine.allowed(it, profile, diets) }
        val searched = if (filters.query.isBlank()) {
            allowed
        } else {
            val needle = filters.query.trim().lowercase()
            allowed.filter { recipe ->
                recipe.titleEn.lowercase().contains(needle) ||
                    recipe.titleAr.contains(needle) ||
                    recipe.ingredients.any {
                        it.id.nameEn.lowercase().contains(needle) || it.id.nameAr.contains(needle)
                    }
            }
        }
        return searched.filter { recipe ->
            (!filters.onlyQuick || recipe.totalMinutes in 1..QUICK_MINUTES) &&
                (!filters.onlySaved || recipe.id in favourites) &&
                (filters.kind == null || recipe.kind() == filters.kind) &&
                (filters.temperature == null || recipe.temperature == filters.temperature) &&
                (filters.maxMinutes == null || recipe.totalMinutes <= filters.maxMinutes) &&
                (filters.budget == null || recipe.budget == filters.budget) &&
                (filters.available.isEmpty() || recipe.uses(filters.available) > 0) &&
                (!filters.noCaffeine || !recipe.containsCaffeine) &&
                (filters.withoutIngredients.isEmpty() ||
                    recipe.ingredients.none { it.id in filters.withoutIngredients })
            // A recipe she said she does not like is never hidden and never removed from a shelf
            // or a search: it drops to the end of the list and the card says why. Hiding it would
            // quietly make her library smaller than she thinks it is.
        }.sortedBy { if (it.id in disliked) 1 else 0 }
    }

    /**
     * One recipe for today: the same one all day, never one she cannot have, and never one she
     * has said she does not like.
     */
    fun suggestForToday(
        recipes: List<Recipe>,
        profile: AllergyProfile,
        diets: Set<Diet>,
        disliked: Set<String>,
        day: LocalDate = LocalDate.now()
    ): Recipe? {
        val allowed = recipes
            .filter { DietEngine.allowed(it, profile, diets) }
            .filterNot { it.id in disliked }
        if (allowed.isEmpty()) return null
        val index = Math.floorMod(day.toEpochDay(), allowed.size.toLong()).toInt()
        return allowed[index]
    }

    /**
     * The easiest thing she can make right now: allowed by her allergies and her diet, not one she
     * said she does not like, quickest first and fewest ingredients after that.
     *
     * One tap, one answer. It is not a recommendation engine and it makes no claim about health:
     * it is the recipe that asks the least of her today.
     */
    fun easiest(
        recipes: List<Recipe>,
        profile: AllergyProfile,
        diets: Set<Diet>,
        disliked: Set<String>,
        available: Set<IngredientId> = emptySet(),
        noCaffeine: Boolean = false
    ): Recipe? = recipes
        .filter { DietEngine.allowed(it, profile, diets) }
        .filterNot { it.id in disliked }
        .filter { available.isEmpty() || it.uses(available) > 0 }
        .filter { !noCaffeine || !it.containsCaffeine }
        .sortedWith(
            compareBy<Recipe> { it.totalMinutes }
                .thenBy { it.ingredients.size }
                .thenBy { it.titleEn }
        )
        .firstOrNull()

    /** Recipes that use the most of what she has, for the kitchen assistant. */
    fun rankedByAvailable(
        recipes: List<Recipe>,
        profile: AllergyProfile,
        diets: Set<Diet>,
        available: Set<IngredientId>
    ): List<Recipe> = recipes
        .filter { DietEngine.allowed(it, profile, diets) }
        .filter { it.uses(available) > 0 }
        .sortedByDescending { it.uses(available) }
}
