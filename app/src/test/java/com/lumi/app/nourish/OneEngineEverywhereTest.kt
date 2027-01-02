package com.lumi.app.nourish

import com.lumi.data.nourish.NourishLibrary
import com.lumi.domain.model.Allergen
import com.lumi.domain.model.AllergyProfile
import com.lumi.domain.model.Diet
import com.lumi.domain.model.DietEngine
import com.lumi.domain.model.IngredientId
import com.lumi.domain.model.Recipe
import com.lumi.domain.model.RecipeFilter
import com.lumi.domain.model.RecipeSelection
import com.lumi.domain.model.SelectionFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * One engine on every food surface.
 *
 * Every way she can meet a recipe - the card on Home, the Nourish shelves, the today card, the
 * search results, favourites, the recipe it opens, the kitchen assistant - is walked here with
 * the same profiles. A surface that grows its own filter, or a second engine that drifts from the
 * first, fails this instead of reaching her plate.
 */
class OneEngineEverywhereTest {

    private val recipes = NourishLibrary.recipes
    private val nutAllergy = AllergyProfile.from("peanut, tree nuts")
    private val vegan = setOf(Diet.VEGAN)

    /** The same recipe lists each surface builds, by the same calls the screens make. */
    private fun surfaces(
        profile: AllergyProfile,
        diets: Set<Diet>,
        favourites: Set<String> = emptySet()
    ): Map<String, List<Recipe>> = mapOf(
        // Home: one recipe for today, the same one all day.
        "home" to listOfNotNull(RecipeSelection.suggestForToday(recipes, profile, diets, emptySet())),
        // The Nourish shelves and the today card on that screen.
        "shelves" to RecipeSelection.visible(recipes, profile, diets, SelectionFilters(), favourites),
        "today-card" to listOfNotNull(RecipeSelection.suggestForToday(recipes, profile, diets, emptySet())),
        // Search runs the same list through the words.
        "search" to RecipeSelection.visible(
            recipes, profile, diets, SelectionFilters(query = "شوكولاتة"), favourites
        ),
        // Favourites is the same list with one filter on it.
        "favourites" to RecipeSelection.visible(
            recipes, profile, diets, SelectionFilters(onlySaved = true), favourites
        ),
        // The kitchen assistant, given almonds in the pantry: the exact case a nut allergy must refuse.
        "kitchen" to RecipeSelection.rankedByAvailable(
            recipes, profile, diets, setOf(IngredientId.ALMONDS, IngredientId.HONEY)
        )
    )

    @Test
    fun theTwoEntrySignaturesAreTheSameEngine() {
        // The data layer asks RecipeFilter.matches with the dietary ids she typed; the screens ask
        // RecipeSelection with Diet values. They must answer the same for every recipe, or a
        // surface reached through the other door would disagree with the ones on screen.
        val profile = AllergyProfile.from("milk, tree nuts, gluten")
        val dietaryIds = setOf("vegan", "gluten-free")
        recipes.forEach { recipe ->
            assertEquals(
                "the two doors disagree about ${recipe.id}",
                DietEngine.allowed(recipe, profile, dietaryIds.mapNotNull { Diet.fromId(it) }.toSet()),
                RecipeFilter.matches(recipe, profile, dietaryIds)
            )
        }
    }

    @Test
    fun aNutAllergyIsRespectedOnEverySurface() {
        surfaces(nutAllergy, emptySet(), favourites = setOf("dark-chocolate")).forEach { (surface, list) ->
            list.forEach { recipe ->
                assertFalse(
                    "$surface offered ${recipe.id}, which contains or may contain nuts",
                    Allergen.NUTS in recipe.contains || Allergen.NUTS in recipe.mayContain
                )
                assertFalse(
                    "$surface offered ${recipe.id}, which contains or may contain peanuts",
                    Allergen.PEANUTS in recipe.contains || Allergen.PEANUTS in recipe.mayContain
                )
            }
        }
    }

    @Test
    fun almondsAndMayContainNutChocolateAreRefusedNotJustRare() {
        // The table's two named cases, checked against the library itself first: if neither recipe
        // exists the rest of this test would pass by accident.
        val withAlmonds = recipes.filter { recipe -> recipe.ingredients.any { it.id == IngredientId.ALMONDS } }
        val withChocolate = recipes.filter { recipe -> recipe.ingredients.any { it.id == IngredientId.CHOCOLATE } }
        assertTrue("no recipe uses almonds, so the exclusion proves nothing", withAlmonds.isNotEmpty())
        assertTrue("no recipe uses chocolate, so the may-contain case proves nothing", withChocolate.isNotEmpty())

        surfaces(nutAllergy, emptySet()).forEach { (surface, list) ->
            val ids = list.map { it.id }.toSet()
            withAlmonds.forEach { assertFalse("$surface offered almonds in ${it.id}", it.id in ids) }
            withChocolate.forEach { assertFalse("$surface offered may-contain-nut chocolate in ${it.id}", it.id in ids) }
        }
    }

    @Test
    fun veganIsRespectedOnEverySurface() {
        surfaces(AllergyProfile(), vegan).forEach { (surface, list) ->
            list.forEach { recipe ->
                assertFalse(
                    "$surface offered ${recipe.id} to a vegan",
                    Allergen.DAIRY in recipe.contains ||
                        Allergen.EGGS in recipe.contains ||
                        Allergen.MEAT in recipe.contains ||
                        Allergen.FISH in recipe.contains ||
                        Allergen.SHELLFISH in recipe.contains ||
                        recipe.ingredients.any { it.id == IngredientId.HONEY }
                )
            }
        }
    }

    @Test
    fun honeyIsNeverOfferedToAVegan() {
        assertTrue(
            "no recipe uses honey, so the vegan case proves nothing",
            recipes.any { recipe -> recipe.ingredients.any { it.id == IngredientId.HONEY } }
        )
        surfaces(AllergyProfile(), vegan).forEach { (surface, list) ->
            list.forEach { recipe ->
                assertFalse(
                    "$surface offered honey in ${recipe.id}",
                    recipe.ingredients.any { it.id == IngredientId.HONEY }
                )
            }
        }
    }

    @Test
    fun aDislikeIsMarkedAndNotHidden() {
        val disliked = recipes.first().id
        val shown = RecipeSelection.visible(
            recipes, AllergyProfile(), emptySet(), SelectionFilters(), emptySet(), setOf(disliked)
        )
        assertTrue("a dislike never removes a recipe from a shelf", shown.any { it.id == disliked })
        assertEquals("a dislike moves it to the end instead", disliked, shown.last().id)
        assertEquals(
            "marking a dislike must not shrink the library",
            recipes.size,
            shown.size
        )
        // And Home never picks it.
        repeat(28) { day ->
            val pick = RecipeSelection.suggestForToday(
                recipes, AllergyProfile(), emptySet(), setOf(disliked),
                java.time.LocalDate.of(2027, 1, 1).plusDays(day.toLong())
            )
            assertFalse("Home offered the recipe she said she does not like", pick?.id == disliked)
        }
    }

    @Test
    fun theOldTagPathIsGone() {
        // The suggestion path that filtered on tag substrings no longer exists, so no surface can
        // fall back to it. If someone adds it back, this says so.
        val methods = com.lumi.domain.repository.NourishRepository::class.java.methods.map { it.name }
        assertFalse("a tag-based suggestion path came back", "suggestion" in methods)
    }
}
