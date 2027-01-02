package com.lumi.app.nourish

import com.lumi.data.nourish.NourishLibrary
import com.lumi.domain.model.AllergyProfile
import com.lumi.domain.model.Diet
import com.lumi.domain.model.RecipeCategory
import com.lumi.domain.model.RecipeSelection
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Two properties the reviewers could only see as promises: the herbal teas carry no caffeine, and
 * an allergy she adds while the app is open is in force on the very next recommendation.
 */
class CaffeineAndFreshnessTest {

    private val recipes = NourishLibrary.recipes
    private val herbal = listOf("ginger-tea", "chamomile-tea", "mint-tea", "anise-tea")

    @Test
    fun theHerbalTeasCarryNoCaffeine() {
        herbal.forEach { id ->
            val recipe = recipes.firstOrNull { it.id == id }
            assertTrue("$id is missing from the library", recipe != null)
            assertFalse("$id is still marked as containing caffeine", recipe!!.containsCaffeine)
        }
    }

    @Test
    fun onlyTeaCoffeeAndChocolateDrinksCarryCaffeine() {
        assertTrue(recipes.first { it.id == "plain-tea" }.containsCaffeine)
        assertTrue(recipes.first { it.id == "plain-coffee" }.containsCaffeine)
        val allowed = setOf("plain-tea", "plain-coffee", "hot-chocolate")
        recipes.filter { it.category == RecipeCategory.DRINK && it.containsCaffeine }.forEach { recipe ->
            assertTrue("${recipe.id} is a drink marked as caffeine, and it is not tea, coffee or chocolate", recipe.id in allowed)
        }
    }

    @Test
    fun anAllergyAddedWhileTheAppIsOpenIsInForceOnTheNextRecommendation() {
        // Nothing between her typing the allergy and the next card: the card is a pure function of
        // the profile she has now, so the recipe that was fine a second ago cannot be offered again.
        val before = AllergyProfile()
        val after = AllergyProfile.from("tree nuts")
        val withNuts = recipes.filter { com.lumi.domain.model.Allergen.NUTS in it.contains || com.lumi.domain.model.Allergen.NUTS in it.mayContain }
        assertTrue("the library has nothing with nuts, so this proves nothing", withNuts.isNotEmpty())

        val start = LocalDate.of(2027, 1, 1)
        val offeredBefore = (0 until 60).mapNotNull {
            RecipeSelection.suggestForToday(recipes, before, emptySet(), emptySet(), start.plusDays(it.toLong()))
        }
        assertTrue("with no allergy the day card may well be a nut recipe", offeredBefore.any { it in withNuts })

        (0 until 60).forEach { day ->
            val pick = RecipeSelection.suggestForToday(recipes, after, emptySet(), emptySet(), start.plusDays(day.toLong()))
            assertFalse(
                "the card still offered ${pick?.id} after the nut allergy was added",
                pick != null && pick in withNuts
            )
        }
        // And the shelves agree on the same day.
        val shelves = RecipeSelection.visible(recipes, after, emptySet(), com.lumi.domain.model.SelectionFilters(), emptySet())
        withNuts.forEach { assertFalse("the shelves still listed ${it.id}", it in shelves) }
        // A vegan change is in force the same way.
        val veganShelf = RecipeSelection.visible(recipes, AllergyProfile(), setOf(Diet.VEGAN), com.lumi.domain.model.SelectionFilters(), emptySet())
        assertTrue(veganShelf.all { com.lumi.domain.model.Allergen.DAIRY !in it.contains })
    }
}
