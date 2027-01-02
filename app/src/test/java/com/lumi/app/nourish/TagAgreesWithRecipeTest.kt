package com.lumi.app.nourish

import com.lumi.data.nourish.NourishLibrary
import com.lumi.domain.model.IngredientId
import com.lumi.domain.model.Temperature
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A label can never disagree with the recipe under it.
 *
 * The round-four review caught tags saying "hot" over orange juice and mint lemonade. Tags are
 * gone from the food screens now, and the one temperature label that is left is checked here
 * against the steps that decide it, so the data cannot drift away from what she reads again.
 */
class TagAgreesWithRecipeTest {

    private val recipes = NourishLibrary.recipes

    /** Words that mean the recipe is actually heated at some point. */
    private val heat = listOf(
        "boil", "boiling", "hot water", "warm", "heat", "cook", "bake", "simmer", "fry",
        "roast", "toast", "soften", "melt", "steep"
    )

    /**
     * Words that mean it is served cold. Whole words only: "slice", "rice", "juice" and "spices"
     * all contain "ice", and none of them is a cold drink.
     */
    private val servedCold = Regex("\\b(ice|iced|fridge|chilled|refrigerate)\\b")

    /**
     * Words that mean it was heated and then left to cool, which is how a lentil salad is room
     * temperature and boiled eggs are still warm. They stop a heated recipe from having to be hot.
     */
    private val cooledDown = Regex("\\bcool(s|ed|ing)?\\b")

    private fun steps(recipe: com.lumi.domain.model.Recipe) = recipe.stepsEn.joinToString(" ").lowercase()

    private fun isServedCold(recipe: com.lumi.domain.model.Recipe) = servedCold.containsMatchIn(steps(recipe))

    private fun isHeated(recipe: com.lumi.domain.model.Recipe) = heat.any { it in steps(recipe) }

    private fun wasCooled(recipe: com.lumi.domain.model.Recipe) = cooledDown.containsMatchIn(steps(recipe))

    @Test
    fun aRecipeServedColdIsNeverLabelledHot() {
        recipes.filter { isServedCold(it) }.forEach { recipe ->
            assertTrue(
                "${recipe.id} is served cold but is labelled ${recipe.temperature}",
                recipe.temperature != Temperature.HOT
            )
        }
    }

    @Test
    fun aRecipeThatIsHeatedAndNotCooledIsLabelledHot() {
        recipes.filter { isHeated(it) && !isServedCold(it) && !wasCooled(it) }.forEach { recipe ->
            assertTrue(
                "${recipe.id} is heated but is labelled ${recipe.temperature}",
                recipe.temperature == Temperature.HOT
            )
        }
    }

    @Test
    fun aRecipeThatIsNeverHeatedIsNeverLabelledHot() {
        recipes.filter { !isHeated(it) }.forEach { recipe ->
            assertTrue(
                "${recipe.id} is never heated but is labelled hot",
                recipe.temperature != Temperature.HOT
            )
        }
    }

    @Test
    fun saltInTheStepsIsInTheIngredientList() {
        // The shopping list is built from ingredients, so salt she is told to add has to be there.
        val offenders = recipes.filter { recipe ->
            recipe.stepsEn.any { "salt" in it.lowercase() } &&
                recipe.ingredients.none { it.id == IngredientId.SALT }
        }.map { it.id }
        assertTrue("salt in the steps but not in the ingredients: $offenders", offenders.isEmpty())
        val arabicOffenders = recipes.filter { recipe ->
            recipe.stepsAr.any { "ملح" in it } &&
                recipe.ingredients.none { it.id == IngredientId.SALT }
        }.map { it.id }
        assertTrue("salt in the Arabic steps but not in the ingredients: $arabicOffenders", arabicOffenders.isEmpty())
    }

    @Test
    fun noFoodItemCarriesAHandWrittenTag() {
        // The old item list carried free tags ("hot", "warming", "protein") that nothing derived
        // and that disagreed with the food under them. The field is gone from the item and from
        // the asset, so a card cannot read a label that was typed by hand. If it comes back, this
        // fails here rather than on her plate.
        val fields = com.lumi.domain.model.NourishItem::class.java.declaredFields.map { it.name }
        assertTrue("a hand-written tag field came back: $fields", "tags" !in fields)
    }
}
