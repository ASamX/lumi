package com.lumi.app.nourish

import com.lumi.data.nourish.NourishLibrary
import com.lumi.domain.model.Allergen
import com.lumi.domain.model.AllergyProfile
import com.lumi.domain.model.AnimalOrigin
import com.lumi.domain.model.Diet
import com.lumi.domain.model.DietEngine
import com.lumi.domain.model.IngredientId
import com.lumi.domain.model.Recipe
import com.lumi.domain.model.RecipeCategory
import com.lumi.domain.model.RecipeIngredient
import com.lumi.domain.model.Temperature
import com.lumi.domain.model.Unit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The allergy filter, walked in every direction.
 *
 * The review found that a woman with a declared nut allergy could be handed almonds, because the
 * old filter compared free text to tags by exact equality. This test walks every allergen
 * against every recipe, and every diet against every recipe, so a missing tag cannot ship again.
 */
class RecipeFilterTest {

    private val recipes = NourishLibrary.recipes

    private fun isExcluded(recipe: Recipe, allergen: Allergen): Boolean =
        !DietEngine.allowed(recipe, AllergyProfile(setOf(allergen)), emptySet())

    @Test
    fun everyAllergenIsCheckedAgainstEveryRecipe() {
        Allergen.entries.forEach { allergen ->
            recipes.forEach { recipe ->
                val expected = allergen in recipe.contains || allergen in recipe.mayContain
                assertEquals(
                    "${recipe.id} / ${allergen.id}: the filter and the ingredients disagree",
                    expected,
                    isExcluded(recipe, allergen)
                )
            }
        }
    }

    @Test
    fun theAlmondsFailureCanNeverComeBack() {
        val nuts = AllergyProfile(setOf(Allergen.NUTS))
        val almonds = recipes.first { it.id == "almonds" }
        assertTrue("almonds must be refused to a nut allergy", !DietEngine.allowed(almonds, nuts, emptySet()))
        assertTrue("almonds must declare nuts", Allergen.NUTS in almonds.contains)
        // And her own words, in both languages, land on the same refusal.
        listOf("nut", "nuts", "مكسرات", "لوز", "بندق").forEach { word ->
            val profile = AllergyProfile.from(word)
            assertTrue("'$word' did not map to a nut allergy", Allergen.NUTS in profile.allergens)
            assertTrue("'$word' left almonds on the table", !DietEngine.allowed(almonds, profile, emptySet()))
        }
    }

    @Test
    fun everyDietIsCheckedAgainstEveryRecipe() {
        Diet.entries.forEach { diet ->
            recipes.forEach { recipe ->
                val expected = when (diet) {
                    Diet.VEGETARIAN -> recipe.ingredients.none {
                        it.id.origin == AnimalOrigin.MEAT || it.id.origin == AnimalOrigin.FISH
                    }
                    Diet.VEGAN -> recipe.ingredients.none {
                        it.id.origin != AnimalOrigin.NONE || it.id == IngredientId.HONEY
                    }
                    Diet.DAIRY_FREE -> Allergen.DAIRY !in recipe.contains &&
                        Allergen.DAIRY !in recipe.mayContain
                    Diet.GLUTEN_FREE -> Allergen.GLUTEN !in recipe.contains &&
                        Allergen.GLUTEN !in recipe.mayContain
                }
                assertEquals(
                    "${recipe.id} / ${diet.id}: the diet result disagrees with the ingredients",
                    expected,
                    DietEngine.allowed(recipe, AllergyProfile(), setOf(diet))
                )
            }
        }
    }

    @Test
    fun incompleteDataIsRefusedToAnyoneWithADeclaredAllergy() {
        val incomplete = Recipe(
            id = "unknown",
            category = RecipeCategory.SNACK,
            temperature = Temperature.ROOM,
            titleEn = "Something",
            titleAr = "حاجة",
            whyEn = "No data.",
            whyAr = "مفيش بيانات.",
            prepMinutes = 0,
            cookMinutes = 0,
            servings = 1,
            ingredients = emptyList(),
            stepsEn = emptyList(),
            stepsAr = emptyList()
        )
        assertTrue("empty data must fail closed", !incomplete.dataComplete)
        assertTrue(
            "a declared allergy must never be offered an unchecked recipe",
            !DietEngine.allowed(incomplete, AllergyProfile(setOf(Allergen.NUTS)), emptySet())
        )
        assertTrue(
            "unmapped free text counts as a declaration, so it also refuses unchecked data",
            !DietEngine.allowed(incomplete, AllergyProfile(unconfirmed = listOf("kiwi")), emptySet())
        )
    }

    @Test
    fun aSubstitutionThatIntroducesHerAllergenIsNotOffered() {
        val eggsToast = recipes.first { it.id == "eggs-toast" }
        val cheeseSwap = eggsToast.substitutions.first { it.forIngredient == IngredientId.EGG }
        val dairy = AllergyProfile(setOf(Allergen.DAIRY))
        assertTrue("this substitution introduces dairy", Allergen.DAIRY in cheeseSwap.introduces)
        assertFalse(
            "a dairy allergy must not be shown a dairy substitution",
            DietEngine.substitutionAllowed(cheeseSwap, dairy)
        )
        assertTrue(
            "with no dairy allergy it is fine to show",
            DietEngine.substitutionAllowed(cheeseSwap, AllergyProfile())
        )
    }

    @Test
    fun freeTextThatWeCannotMapStillFiltersAndNeverCrashes() {
        val kiwi = AllergyProfile.from("kiwi")
        assertTrue("kiwi does not map to a controlled allergen", kiwi.allergens.isEmpty())
        assertTrue("but it is kept, not dropped", kiwi.unconfirmed.contains("kiwi"))
        assertTrue(
            "and unmapped text never empties the library by itself",
            recipes.all { DietEngine.allowed(it, kiwi, emptySet()) }
        )
        val lactose = AllergyProfile.from("lactose")
        assertTrue("lactose maps to dairy", Allergen.DAIRY in lactose.allergens)
        val mixed = AllergyProfile.from("lactose, kiwi")
        assertTrue(Allergen.DAIRY in mixed.allergens)
        assertTrue(mixed.unconfirmed.contains("kiwi"))
    }

    @Test
    fun anAllergyOutsideTheTenIsReportedAsUncheckedNotTreatedAsSafe() {
        // Direction one: a declared allergen keeps off every recipe whose ingredients carry it.
        // The allergen is picked from the library rather than hard-coded, so this keeps meaning
        // something whatever the recipe set holds: the claim is about the rule, not one recipe.
        val carried = Allergen.entries.first { allergen -> recipes.any { allergen in it.contains } }
        val profile = AllergyProfile(setOf(carried))
        val carriers = recipes.filter { carried in it.contains }
        assertTrue("the library carries at least one of the ten", carriers.isNotEmpty())
        carriers.forEach { recipe ->
            assertTrue(
                "${recipe.id} carries ${carried.id} but was offered to that allergy",
                !DietEngine.allowed(recipe, profile, emptySet())
            )
        }
        assertTrue("a mapped allergen leaves nothing unchecked", DietEngine.unchecked(profile).isEmpty())

        // Direction two: an allergy the list cannot cover is reported, never counted as checked.
        val kiwi = AllergyProfile.from("kiwi")
        assertEquals(listOf("kiwi"), DietEngine.unchecked(kiwi))
        recipes.forEach { recipe ->
            // It is still allowed, because no ingredient is kiwi. The screen must say so, and the
            // engine hands the caller the exact words to say it with.
            assertTrue(DietEngine.allowed(recipe, kiwi, emptySet()))
            assertTrue(DietEngine.unchecked(kiwi).isNotEmpty())
        }

        // Both at once: the mapped half still filters, the unmapped half is still reported.
        val mixed = AllergyProfile.from(carried.id + ", kiwi")
        assertEquals(listOf("kiwi"), DietEngine.unchecked(mixed))
        carriers.forEach { recipe ->
            assertTrue(!DietEngine.allowed(recipe, mixed, emptySet()))
        }
    }

    @Test
    fun everyIngredientCarriesTheAllergensItActuallyHas() {
        // Written by hand from what each ingredient is, not read back from the enum. The walk test
        // above compares the engine against the same declarations it is checking, so a missing or
        // wrong declaration passed green; this table is the thing that would catch it. Anything
        // not named here is expected to carry nothing, which is also a hand-written expectation.
        val expected = mapOf(
            IngredientId.MILK to setOf(Allergen.DAIRY),
            IngredientId.BUTTER to setOf(Allergen.DAIRY),
            IngredientId.CHEESE to setOf(Allergen.DAIRY),
            IngredientId.YOGHURT to setOf(Allergen.DAIRY),
            IngredientId.CREAM to setOf(Allergen.DAIRY),
            IngredientId.WHEAT_BREAD to setOf(Allergen.GLUTEN),
            IngredientId.PASTA to setOf(Allergen.GLUTEN),
            IngredientId.FLOUR to setOf(Allergen.GLUTEN),
            IngredientId.OATS to setOf(Allergen.GLUTEN),
            IngredientId.SOY_SAUCE to setOf(Allergen.SOY, Allergen.GLUTEN),
            IngredientId.ALMONDS to setOf(Allergen.NUTS),
            IngredientId.PEANUTS to setOf(Allergen.PEANUTS),
            IngredientId.TAHINI to setOf(Allergen.SESAME),
            IngredientId.SESAME_SEEDS to setOf(Allergen.SESAME),
            IngredientId.EGG to setOf(Allergen.EGGS),
            IngredientId.CHICKEN to setOf(Allergen.MEAT),
            IngredientId.BEEF to setOf(Allergen.MEAT),
            IngredientId.FISH to setOf(Allergen.FISH),
            IngredientId.SHRIMP to setOf(Allergen.SHELLFISH)
        )
        IngredientId.entries.forEach { ingredient ->
            assertEquals(
                "${ingredient.name}: the declaration and what the ingredient is disagree",
                expected[ingredient] ?: emptySet<Allergen>(),
                ingredient.allergens
            )
        }
    }

    @Test
    fun chocolateSaysMayContainRatherThanContains() {
        // Made on lines that also run milk and soy. It is not in every bar, so it is a may-contain:
        // a recipe with chocolate says "may contain dairy", not "contains dairy".
        assertEquals(emptySet<Allergen>(), IngredientId.CHOCOLATE.allergens)
        assertTrue(IngredientId.CHOCOLATE.mayContain.contains(Allergen.DAIRY))
        assertTrue(IngredientId.CHOCOLATE.mayContain.contains(Allergen.SOY))
    }

    @Test
    fun everyRecipeThatUsesSaltListsIt() {
        recipes.forEach { recipe ->
            val steps = (recipe.stepsEn + recipe.stepsAr).joinToString(" ")
            val mentions = steps.contains("salt", ignoreCase = true) || steps.contains("ملح")
            if (mentions) {
                assertTrue(
                    "${recipe.id} uses salt in its steps but does not list it, so a shopping list built from it sends her out without salt",
                    recipe.ingredients.any { it.id == IngredientId.SALT }
                )
            }
        }
    }

    @Test
    fun everyIngredientSpeaksBothLanguages() {
        IngredientId.entries.forEach { ingredient ->
            assertTrue("${ingredient.name} has no English name", ingredient.nameEn.isNotBlank())
            assertTrue("${ingredient.name} has no Arabic name", ingredient.nameAr.isNotBlank())
        }
        Unit.entries.forEach { unit ->
            assertTrue("unit ${unit.name} has no Arabic name", unit.ar.isNotBlank() || unit == Unit.PIECE)
        }
        Allergen.entries.forEach { allergen ->
            assertTrue("${allergen.id} has no Arabic name", allergen.nameAr.isNotBlank())
        }
    }

    @Test
    fun everyRecipeIsCompleteAndBilingual() {
        assertTrue("the library should cover a month without repeating: ${recipes.size}", recipes.size >= 40)
        assertEquals("two recipes share an id", recipes.size, recipes.map { it.id }.toSet().size)
        recipes.forEach { recipe ->
            assertTrue("${recipe.id}: incomplete data", recipe.dataComplete)
            assertTrue("${recipe.id}: no ingredients", recipe.ingredients.size >= 1)
            assertTrue("${recipe.id}: fewer than two steps", recipe.stepsEn.size >= 2)
            assertEquals("${recipe.id}: Arabic steps do not match", recipe.stepsEn.size, recipe.stepsAr.size)
            assertTrue("${recipe.id}: no English reason", recipe.whyEn.isNotBlank())
            assertTrue("${recipe.id}: no Arabic reason", recipe.whyAr.isNotBlank())
            recipe.ingredients.forEach { ingredient ->
                assertTrue("${recipe.id}: ${ingredient.id} has no quantity", ingredient.quantity(com.lumi.domain.model.Language.ENGLISH).isNotBlank())
                assertTrue("${recipe.id}: ${ingredient.id} has no Arabic quantity", ingredient.quantity(com.lumi.domain.model.Language.ARABIC).isNotBlank())
            }
        }
    }

    @Test
    fun everyRecipeThatContainsSomethingSaysWhatToDoInstead() {
        recipes.filter { it.contains.isNotEmpty() || it.mayContain.isNotEmpty() }.forEach { recipe ->
            assertTrue(
                "${recipe.id} names an allergen but offers no substitution",
                recipe.substitutions.isNotEmpty()
            )
            recipe.substitutions.forEach { substitution ->
                assertTrue("${recipe.id}: a substitution with no words", substitution.replacement.isNotBlank())
                assertTrue("${recipe.id}: a substitution with no Arabic", substitution.replacementAr.isNotBlank())
            }
        }
    }

    @Test
    fun noRecipeClaimsAnEffectOnHerBody() {
        val banned = listOf("helps with", "calming", "soothes", "settling", "mood", "energy",
            "iron", "magnesium", "calcium", "potassium", "vitamin", "protein",
            "بيهدي", "بيسكن", "طاقة", "حديد", "كالسيوم", "مغنيسيوم", "فيتامين")
        recipes.forEach { recipe ->
            banned.forEach { word ->
                assertTrue(
                    "${recipe.id} makes a claim: '$word' in ${recipe.whyEn}",
                    !recipe.whyEn.lowercase().contains(word) && !recipe.whyAr.contains(word)
                )
            }
        }
    }

    @Test
    fun everyCategoryTheBlueprintNamesHasRecipes() {
        com.lumi.domain.model.RecipeCategory.entries.forEach { category ->
            val inCategory = recipes.filter { it.category == category }
            assertTrue("no recipes in ${category.id}", inCategory.size >= 3)
        }
        assertTrue(
            "there should be both hot and cold drinks",
            recipes.count { it.category == com.lumi.domain.model.RecipeCategory.DRINK && it.temperature == com.lumi.domain.model.Temperature.HOT } >= 3 &&
                recipes.count { it.category == com.lumi.domain.model.RecipeCategory.DRINK && it.temperature == com.lumi.domain.model.Temperature.COLD } >= 2
        )
    }

    @Test
    fun caffeineIsModelledWhereItExists() {
        val chocolate = recipes.first { it.id == "dark-chocolate" }
        assertTrue("dark chocolate contains caffeine", chocolate.containsCaffeine)
        val milk = recipes.first { it.id == "warm-milk-honey" }
        assertFalse("warm milk does not", milk.containsCaffeine)
    }

    // --- everyday comfort: the discovery chips, and the one-tap answer -----------------------

    private val none = AllergyProfile(emptySet())
    private val noDiets = emptySet<Diet>()

    private fun visibleWith(filters: com.lumi.domain.model.SelectionFilters) =
        com.lumi.domain.model.RecipeSelection.visible(
            recipes = recipes,
            profile = none,
            diets = noDiets,
            filters = filters,
            favourites = emptySet()
        )

    @Test
    fun hotAndColdShowOnlyWhatIsActuallyHotOrCold() {
        val hot = visibleWith(com.lumi.domain.model.SelectionFilters(temperature = Temperature.HOT))
        val cold = visibleWith(com.lumi.domain.model.SelectionFilters(temperature = Temperature.COLD))
        assertTrue("there are hot recipes to show", hot.isNotEmpty())
        assertTrue("there are cold recipes to show", cold.isNotEmpty())
        assertTrue(hot.all { it.temperature == Temperature.HOT })
        assertTrue(cold.all { it.temperature == Temperature.COLD })
        assertTrue("nothing is both", hot.none { it.id in cold.map { c -> c.id } })
    }

    @Test
    fun aTimeLimitNeverShowsSomethingSlowerThanIt() {
        listOf(15, 30).forEach { minutes ->
            val shown = visibleWith(com.lumi.domain.model.SelectionFilters(maxMinutes = minutes))
            assertTrue("${minutes}min filter returns something", shown.isNotEmpty())
            assertTrue(
                "a ${minutes}min filter showed a slower recipe",
                shown.all { it.totalMinutes <= minutes }
            )
        }
    }

    @Test
    fun noCaffeineMeansTheCoffeeAndTeaAreGoneAndNothingElse() {
        val without = visibleWith(com.lumi.domain.model.SelectionFilters(noCaffeine = true))
        assertTrue(without.none { it.containsCaffeine })
        val with = visibleWith(com.lumi.domain.model.SelectionFilters())
        assertEquals(
            "the filter removes exactly the recipes that carry caffeine",
            with.count { !it.containsCaffeine },
            without.size
        )
    }

    @Test
    fun whatSheHasIsWhatTheRecipesUse() {
        val has = setOf(IngredientId.MILK)
        val shown = visibleWith(com.lumi.domain.model.SelectionFilters(available = has))
        assertTrue(shown.all { it.uses(has) > 0 })
    }

    @Test
    fun anIngredientSheDislikesTakesItsRecipesOut() {
        val without = visibleWith(
            com.lumi.domain.model.SelectionFilters(withoutIngredients = setOf(IngredientId.COFFEE))
        )
        assertTrue(without.none { recipe -> recipe.ingredients.any { it.id == IngredientId.COFFEE } })
    }

    @Test
    fun theEasiestIsTheQuickestOneSheCanActuallyHave() {
        val easy = com.lumi.domain.model.RecipeSelection.easiest(
            recipes = recipes,
            profile = AllergyProfile(setOf(Allergen.NUTS)),
            diets = setOf(Diet.VEGAN),
            disliked = emptySet()
        )
        assertTrue("there is always something", easy != null)
        val allowed = recipes
            .filter { DietEngine.allowed(it, AllergyProfile(setOf(Allergen.NUTS)), setOf(Diet.VEGAN)) }
        assertEquals(
            "the easiest must be the quickest of what she is allowed",
            allowed.minOf { it.totalMinutes },
            easy!!.totalMinutes
        )
    }

    @Test
    fun theEasiestIsNeverOneSheSaidSheDislikes() {
        val disliked = recipes.take(3).map { it.id }.toSet()
        val easy = com.lumi.domain.model.RecipeSelection.easiest(
            recipes = recipes,
            profile = none,
            diets = noDiets,
            disliked = disliked
        )
        assertFalse("a disliked recipe was offered as the easy one", easy!!.id in disliked)
    }
}
