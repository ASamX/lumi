package com.lumi.app.nourish

import com.lumi.data.nourish.NourishLibrary
import com.lumi.domain.model.Allergen
import com.lumi.domain.model.AllergyProfile
import com.lumi.domain.model.Aisle
import com.lumi.domain.model.IngredientId
import com.lumi.domain.model.aisle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The allergen declarations themselves, which the rest of the suite takes on trust.
 *
 * `everyAllergenIsCheckedAgainstEveryRecipe` compares the engine against `recipe.contains`, and
 * both read the allergens declared on `IngredientId`. If a declaration is wrong or missing, those
 * two agree and the walk test passes. This file pins the declarations, one row per ingredient, so
 * a wrong one fails the build instead of shipping.
 *
 * This file is a specification, not a snapshot. When a row has to change, the data changes and
 * this file is re-issued with the new value and the reason; the expected values are not edited in
 * place to turn a red test green.
 *
 * Rows that carry a decision, and why:
 *  - Oats declare gluten. Oats are usually cross-contaminated with wheat and the app already
 *    offers gluten-free oats as the substitution, so it cannot also call plain oats clean.
 *  - Tea and coffee declare no allergen. What they carry is caffeine, which is a property of the
 *    recipe, not an allergen.
 *  - Stock is not in the list at all. It returns split into chicken stock and vegetable stock,
 *    each declaring its own facts, when a recipe needs it.
 *  - Dark chocolate may contain dairy, soy and nuts. It is made on lines that run milk and soy,
 *    and nut traces are common, so this lives on the ingredient instead of being patched onto the
 *    two chocolate recipes.
 */
class IngredientAllergenTableTest {

    /**
     * Every ingredient the library can use, and exactly what it certainly carries.
     * A new ingredient with no row here fails `theTableCoversEveryIngredient`.
     */
    private val declared: Map<IngredientId, Set<Allergen>> = mapOf(
        IngredientId.MILK to setOf(Allergen.DAIRY),
        IngredientId.BUTTER to setOf(Allergen.DAIRY),
        IngredientId.CHEESE to setOf(Allergen.DAIRY),
        IngredientId.YOGHURT to setOf(Allergen.DAIRY),
        IngredientId.CREAM to setOf(Allergen.DAIRY),
        IngredientId.WHEAT_BREAD to setOf(Allergen.GLUTEN),
        IngredientId.PASTA to setOf(Allergen.GLUTEN),
        IngredientId.FLOUR to setOf(Allergen.GLUTEN),
        IngredientId.OATS to setOf(Allergen.GLUTEN),
        IngredientId.RICE to emptySet(),
        IngredientId.LENTILS to emptySet(),
        IngredientId.CHICKPEAS to emptySet(),
        IngredientId.FAVA to emptySet(),
        IngredientId.ALMONDS to setOf(Allergen.NUTS),
        IngredientId.PEANUTS to setOf(Allergen.PEANUTS),
        IngredientId.TAHINI to setOf(Allergen.SESAME),
        IngredientId.SESAME_SEEDS to setOf(Allergen.SESAME),
        IngredientId.HONEY to emptySet(),
        IngredientId.SUGAR to emptySet(),
        IngredientId.EGG to setOf(Allergen.EGGS),
        IngredientId.CHICKEN to setOf(Allergen.MEAT),
        IngredientId.BEEF to setOf(Allergen.MEAT),
        IngredientId.FISH to setOf(Allergen.FISH),
        IngredientId.SHRIMP to setOf(Allergen.SHELLFISH),
        IngredientId.SOY_SAUCE to setOf(Allergen.SOY, Allergen.GLUTEN),
        IngredientId.TOMATO to emptySet(),
        IngredientId.CUCUMBER to emptySet(),
        IngredientId.ONION to emptySet(),
        IngredientId.GARLIC to emptySet(),
        IngredientId.GINGER to emptySet(),
        IngredientId.LEMON to emptySet(),
        IngredientId.MINT to emptySet(),
        IngredientId.CHAMOMILE to emptySet(),
        IngredientId.ANISE to emptySet(),
        IngredientId.HIBISCUS to emptySet(),
        IngredientId.TEA to emptySet(),
        IngredientId.COFFEE to emptySet(),
        IngredientId.CINNAMON to emptySet(),
        IngredientId.CUMIN to emptySet(),
        IngredientId.SALT to emptySet(),
        IngredientId.OIL to emptySet(),
        IngredientId.OLIVE_OIL to emptySet(),
        IngredientId.POTATO to emptySet(),
        IngredientId.SWEET_POTATO to emptySet(),
        IngredientId.CARROT to emptySet(),
        IngredientId.PEAS to emptySet(),
        IngredientId.SPINACH to emptySet(),
        IngredientId.BANANA to emptySet(),
        IngredientId.DATES to emptySet(),
        IngredientId.APPLE to emptySet(),
        IngredientId.CHOCOLATE to emptySet(),
        IngredientId.CORN to emptySet(),
        IngredientId.WATER to emptySet(),
        IngredientId.VANILLA to emptySet(),
        IngredientId.ORANGE to emptySet(),
        IngredientId.STRAWBERRY to emptySet(),
        IngredientId.HERBS to emptySet(),
        IngredientId.SPICES to emptySet(),
    )

    /** What each ingredient may carry without always carrying it. */
    private val mayCarry: Map<IngredientId, Set<Allergen>> = mapOf(
        IngredientId.MILK to emptySet(),
        IngredientId.BUTTER to emptySet(),
        IngredientId.CHEESE to emptySet(),
        IngredientId.YOGHURT to emptySet(),
        IngredientId.CREAM to emptySet(),
        IngredientId.WHEAT_BREAD to emptySet(),
        IngredientId.PASTA to emptySet(),
        IngredientId.FLOUR to emptySet(),
        IngredientId.OATS to emptySet(),
        IngredientId.RICE to emptySet(),
        IngredientId.LENTILS to emptySet(),
        IngredientId.CHICKPEAS to emptySet(),
        IngredientId.FAVA to emptySet(),
        IngredientId.ALMONDS to emptySet(),
        IngredientId.PEANUTS to emptySet(),
        IngredientId.TAHINI to emptySet(),
        IngredientId.SESAME_SEEDS to emptySet(),
        IngredientId.HONEY to emptySet(),
        IngredientId.SUGAR to emptySet(),
        IngredientId.EGG to emptySet(),
        IngredientId.CHICKEN to emptySet(),
        IngredientId.BEEF to emptySet(),
        IngredientId.FISH to emptySet(),
        IngredientId.SHRIMP to emptySet(),
        IngredientId.SOY_SAUCE to emptySet(),
        IngredientId.TOMATO to emptySet(),
        IngredientId.CUCUMBER to emptySet(),
        IngredientId.ONION to emptySet(),
        IngredientId.GARLIC to emptySet(),
        IngredientId.GINGER to emptySet(),
        IngredientId.LEMON to emptySet(),
        IngredientId.MINT to emptySet(),
        IngredientId.CHAMOMILE to emptySet(),
        IngredientId.ANISE to emptySet(),
        IngredientId.HIBISCUS to emptySet(),
        IngredientId.TEA to emptySet(),
        IngredientId.COFFEE to emptySet(),
        IngredientId.CINNAMON to emptySet(),
        IngredientId.CUMIN to emptySet(),
        IngredientId.SALT to emptySet(),
        IngredientId.OIL to emptySet(),
        IngredientId.OLIVE_OIL to emptySet(),
        IngredientId.POTATO to emptySet(),
        IngredientId.SWEET_POTATO to emptySet(),
        IngredientId.CARROT to emptySet(),
        IngredientId.PEAS to emptySet(),
        IngredientId.SPINACH to emptySet(),
        IngredientId.BANANA to emptySet(),
        IngredientId.DATES to emptySet(),
        IngredientId.APPLE to emptySet(),
        IngredientId.CHOCOLATE to setOf(Allergen.DAIRY, Allergen.SOY, Allergen.NUTS),
        IngredientId.CORN to emptySet(),
        IngredientId.WATER to emptySet(),
        IngredientId.VANILLA to emptySet(),
        IngredientId.ORANGE to emptySet(),
        IngredientId.STRAWBERRY to emptySet(),
        IngredientId.HERBS to emptySet(),
        IngredientId.SPICES to emptySet(),
    )

    @Test
    fun theTableCoversEveryIngredient() {
        assertEquals(
            "an ingredient was added or removed without a row in the allergen table",
            IngredientId.entries.toSet(),
            declared.keys
        )
        assertEquals(
            "an ingredient was added or removed without a row in the may-contain table",
            IngredientId.entries.toSet(),
            mayCarry.keys
        )
    }

    @Test
    fun everyIngredientDeclaresExactlyWhatTheTableSays() {
        IngredientId.entries.forEach { ingredient ->
            assertEquals(
                "${ingredient.name}: the allergen declaration and the table disagree",
                declared.getValue(ingredient),
                ingredient.allergens
            )
            assertEquals(
                "${ingredient.name}: the may-contain declaration and the table disagree",
                mayCarry.getValue(ingredient),
                ingredient.mayContain
            )
        }
    }

    @Test
    fun nothingIsBothCertainAndUncertain() {
        IngredientId.entries.forEach { ingredient ->
            val both = ingredient.allergens intersect ingredient.mayContain
            assertTrue(
                "${ingredient.name} declares $both as both contains and may-contain",
                both.isEmpty()
            )
        }
    }

    /** Stock left the library. It comes back split, not as one ambiguous ingredient. */
    @Test
    fun stockStaysOutUntilItIsSplitInTwo() {
        val names = IngredientId.entries.map { it.name }
        assertTrue(
            "stock came back as one ingredient; it has to arrive split into chicken and vegetable",
            "STOCK" !in names
        )
    }

    /**
     * The chocolate warning must survive moving from the recipes to the ingredient.
     *
     * This is a behavioural test on purpose: it reads what a recipe actually may contain, so if
     * the ingredient's may-contain is declared but never wired into `Recipe.mayContain`, the
     * warning disappears and this test says so.
     */
    @Test
    fun theChocolateWarningSurvivesTheMove() {
        listOf("dark-chocolate", "hot-chocolate").forEach { id ->
            val recipe = NourishLibrary.recipes.first { it.id == id }
            assertTrue(
                "$id lost its dairy warning when the declaration moved to the ingredient",
                Allergen.DAIRY in recipe.mayContain || Allergen.DAIRY in recipe.contains
            )
            assertTrue("$id lost its soy warning", Allergen.SOY in recipe.mayContain || Allergen.SOY in recipe.contains)
            assertTrue("$id lost its nut warning", Allergen.NUTS in recipe.mayContain || Allergen.NUTS in recipe.contains)
        }
    }

    /**
     * A recipe may add what a normal kitchen adds. It may not re-declare what an ingredient has
     * already declared, because that is the hand-tagging the schema exists to stop.
     */
    @Test
    fun noRecipeHandPatchesWhatAnIngredientAlreadyDeclares() {
        NourishLibrary.recipes.forEach { recipe ->
            val fromIngredients = recipe.ingredients.flatMap { it.id.allergens + it.id.mayContain }.toSet()
            val duplicated = recipe.mayContainExtra intersect fromIngredients
            assertTrue(
                "${recipe.id} hand-tags $duplicated, which its ingredients already declare",
                duplicated.isEmpty()
            )
        }
    }

    /**
     * Free text is what she actually types. Every one of these must land on the right allergen.
     *
     * "peanut" must not land on tree nuts, and the dairy words she would really use must not fall
     * through to "unchecked", because unchecked text only blocks the one ingredient whose name it
     * matches and leaves every other milk recipe on the table.
     */
    @Test
    fun freeTextLandsOnTheRightAllergen() {
        val expected = mapOf(
            "peanut" to Allergen.PEANUTS,
            "peanuts" to Allergen.PEANUTS,
            "فول سوداني" to Allergen.PEANUTS,
            "nut" to Allergen.NUTS,
            "almond" to Allergen.NUTS,
            "butter" to Allergen.DAIRY,
            "cream" to Allergen.DAIRY,
            "yoghurt" to Allergen.DAIRY,
            "yogurt" to Allergen.DAIRY,
            "زبدة" to Allergen.DAIRY,
            "قشطة" to Allergen.DAIRY,
            "زبادي" to Allergen.DAIRY,
            "barley" to Allergen.GLUTEN,
            "شعير" to Allergen.GLUTEN
        )
        expected.forEach { (text, allergen) ->
            assertEquals("'$text' mapped to the wrong allergen", setOf(allergen), AllergyProfile.from(text).allergens)
        }
    }

    /**
     * A substitution that hands her an allergen she declared is the failure the filter exists to
     * prevent, and `introduces` is hand-written, so it is exactly the field that goes stale.
     */
    @Test
    fun everyRiskySubstitutionDeclaresWhatItIntroduces() {
        val carries = mapOf(
            "plant milk" to setOf(Allergen.SOY, Allergen.NUTS),
            "لبن نباتي" to setOf(Allergen.SOY, Allergen.NUTS),
            "seeds" to setOf(Allergen.SESAME),
            "بزر" to setOf(Allergen.SESAME)
        )
        NourishLibrary.recipes.forEach { recipe ->
            recipe.substitutions.forEach { swap ->
                carries.forEach { (word, allergens) ->
                    val named = swap.replacement.lowercase().contains(word) || swap.replacementAr.contains(word)
                    if (named) {
                        assertTrue(
                            "${recipe.id}: '${swap.replacement}' can carry $allergens but declares ${swap.introduces}",
                            swap.introduces.containsAll(allergens)
                        )
                    }
                }
            }
        }
    }

    /**
     * The shopping list groups by aisle. `IngredientId.aisle()` ends in `else -> PANTRY`, so a
     * wrong row is silent: the ingredient simply appears under Cupboard.
     */
    @Test
    fun theShoppingListPutsThingsInTheRightAisle() {
        assertEquals("fresh green herbs are produce", Aisle.PRODUCE, IngredientId.HERBS.aisle())
        assertEquals("oil is in the cupboard", Aisle.PANTRY, IngredientId.OIL.aisle())
        assertEquals("olive oil is in the cupboard", Aisle.PANTRY, IngredientId.OLIVE_OIL.aisle())
        assertEquals(
            "only water belongs in Other",
            listOf(IngredientId.WATER),
            IngredientId.entries.filter { it.aisle() == Aisle.OTHER }
        )
    }
}
