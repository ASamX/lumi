package com.lumi.app.nourish

import com.lumi.data.nourish.NourishLibrary
import com.lumi.domain.model.Allergen
import com.lumi.domain.model.AllergyProfile
import com.lumi.domain.model.Diet
import com.lumi.domain.model.IngredientId
import com.lumi.domain.model.RecipeKind
import com.lumi.domain.model.RecipeSelection
import com.lumi.domain.model.SelectionFilters
import com.lumi.domain.model.Temperature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Choosing what to show her, and the empty state that must never fall back. */
class RecipeSelectionTest {

    private val recipes = NourishLibrary.recipes
    private val noAllergy = AllergyProfile()

    private fun visible(
        filters: SelectionFilters = SelectionFilters(),
        profile: AllergyProfile = noAllergy,
        diets: Set<Diet> = emptySet(),
        favourites: Set<String> = emptySet(),
        disliked: Set<String> = emptySet()
    ) = RecipeSelection.visible(recipes, profile, diets, filters, favourites, disliked)

    @Test
    fun theUnfilteredListIsEverything() {
        assertEquals(recipes.size, visible().size)
    }

    @Test
    fun aFilterThatMatchesNothingReturnsNothingAndNeverFallsBack() {
        val nothing = visible(SelectionFilters(query = "zzzz"))
        assertTrue("an empty search must stay empty", nothing.isEmpty())
        val impossible = visible(SelectionFilters(maxMinutes = 0))
        assertTrue("an impossible time filter must stay empty", impossible.isEmpty())
    }

    @Test
    fun quickRecipesAreActuallyQuick() {
        val quick = visible(SelectionFilters(onlyQuick = true))
        assertTrue("there should be quick recipes", quick.isNotEmpty())
        assertTrue(quick.all { it.totalMinutes in 1..RecipeSelection.QUICK_MINUTES })
    }

    @Test
    fun savedShowsOnlySaved() {
        val saved = recipes.take(3).map { it.id }.toSet()
        val result = visible(SelectionFilters(onlySaved = true), favourites = saved)
        assertEquals(saved, result.map { it.id }.toSet())
        assertTrue(visible(SelectionFilters(onlySaved = true)).isEmpty())
    }

    @Test
    fun kindAndTemperatureNarrowItHonestly() {
        val drinks = visible(SelectionFilters(kind = RecipeKind.DRINK))
        assertTrue(drinks.isNotEmpty())
        assertTrue(drinks.all { it.category.id == "drink" })
        val cold = visible(SelectionFilters(temperature = Temperature.COLD))
        assertTrue(cold.all { it.temperature == Temperature.COLD })
    }

    @Test
    fun aDeclaredAllergyFiltersEveryFilteredViewToo() {
        val nuts = AllergyProfile(setOf(Allergen.NUTS))
        listOf(
            SelectionFilters(),
            SelectionFilters(onlyQuick = true),
            SelectionFilters(kind = RecipeKind.FOOD),
            SelectionFilters(query = "a")
        ).forEach { filters ->
            val result = visible(filters, nuts)
            assertTrue(
                "an allergen appeared in ${filters}",
                result.none { Allergen.NUTS in it.contains || Allergen.NUTS in it.mayContain }
            )
        }
    }

    @Test
    fun todayIsOneRecipeAndNeverOneSheCannotHave() {
        val nuts = AllergyProfile(setOf(Allergen.NUTS))
        val day = LocalDate.of(2026, 12, 31)
        val pick = RecipeSelection.suggestForToday(recipes, nuts, emptySet(), emptySet(), day)
        assertTrue("there should be a pick", pick != null)
        assertTrue(Allergen.NUTS !in pick!!.contains && Allergen.NUTS !in pick.mayContain)
        assertEquals("the same day gives the same pick", pick.id,
            RecipeSelection.suggestForToday(recipes, nuts, emptySet(), emptySet(), day)!!.id)
        val avoided = RecipeSelection.suggestForToday(recipes, nuts, emptySet(), setOf(pick.id), day)
        assertTrue("a disliked pick is skipped", avoided == null || avoided.id != pick.id)
    }

    @Test
    fun whenEveryAllergenIsDeclaredThePickCarriesNoneOfThem() {
        val everything = AllergyProfile(Allergen.entries.toSet())
        val pick = RecipeSelection.suggestForToday(recipes, everything, emptySet(), emptySet())
        // A recipe can still be offered if it genuinely contains none of them, but then it must
        // be one of the recipes with nothing on the list at all.
        if (pick != null) {
            assertTrue("a pick carried an allergen", pick.contains.isEmpty() && pick.mayContain.isEmpty())
        }
    }

    @Test
    fun nothingLeftMeansNoPickRatherThanTheFullList() {
        val everything = AllergyProfile(Allergen.entries.toSet())
        val allIds = recipes.map { it.id }.toSet()
        assertNull(
            "with nothing left, there is no pick, and the library is not offered as a fallback",
            RecipeSelection.suggestForToday(recipes, everything, emptySet(), allIds)
        )
    }

    @Test
    fun theKitchenAssistantRanksByWhatSheHas() {
        val have = setOf(IngredientId.MILK, IngredientId.HONEY, IngredientId.BANANA)
        val ranked = RecipeSelection.rankedByAvailable(recipes, noAllergy, emptySet(), have)
        assertTrue(ranked.isNotEmpty())
        assertTrue("every result uses something she has", ranked.all { it.uses(have) > 0 })
        assertEquals(
            "the best match comes first",
            ranked.maxOf { it.uses(have) },
            ranked.first().uses(have)
        )
    }

    /**
     * A recipe she said she does not like is ranked and marked, never hidden.
     *
     * Hiding it would make her library smaller than she thinks it is, and a shelf that quietly
     * drops things is a shelf she stops trusting. So: still there, still openable, sorted last,
     * with a line saying why, never today's pick, and the saved list is exactly the saved list.
     */
    @Test
    fun aDislikedRecipeStaysVisibleAndMovesToTheEnd() {
        val dislikedId = recipes.first().id
        val shown = visible(disliked = setOf(dislikedId))
        assertEquals("nothing disappears when she dislikes it", recipes.size, shown.size)
        assertTrue("it is still in the list", shown.any { it.id == dislikedId })
        assertEquals("it moves to the end", dislikedId, shown.last().id)
        assertEquals(
            "and nothing else moves",
            visible().filterNot { it.id == dislikedId }.map { it.id },
            shown.filterNot { it.id == dislikedId }.map { it.id }
        )
    }

    @Test
    fun aDislikedRecipeIsStillFoundBySearchAndFilters() {
        val dislikedId = recipes.first().id
        val title = recipes.first().titleEn
        val found = visible(
            filters = SelectionFilters(query = title),
            disliked = setOf(dislikedId)
        )
        assertTrue("search still finds it", found.any { it.id == dislikedId })
        val saved = visible(
            filters = SelectionFilters(onlySaved = true),
            favourites = setOf(dislikedId),
            disliked = setOf(dislikedId)
        )
        assertEquals("the saved list is exactly what she saved", listOf(dislikedId), saved.map { it.id })
    }

    @Test
    fun aDislikedRecipeIsNeverTodaysSuggestion() {
        val dislikedId = recipes.first().id
        val days = (0L..40L).map { LocalDate.of(2026, 1, 1).plusDays(it) }
        val picks = days.mapNotNull { day ->
            RecipeSelection.suggestForToday(recipes, noAllergy, emptySet(), setOf(dislikedId), day)
        }
        assertTrue("she gets a suggestion on most days", picks.size > 30)
        assertTrue(
            "never the one she said she does not like",
            picks.none { it.id == dislikedId }
        )
    }
}
