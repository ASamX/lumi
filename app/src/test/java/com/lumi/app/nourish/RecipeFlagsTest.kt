package com.lumi.app.nourish

import com.lumi.data.nourish.NourishLibrary
import com.lumi.domain.model.Allergen
import com.lumi.domain.model.Language
import com.lumi.domain.model.RecipeFlags
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A card that is marked has to say why. A dislike and a may-contain are different things, and she
 * should not have to guess which one she is looking at.
 */
class RecipeFlagsTest {

    private val recipes = NourishLibrary.recipes

    @Test
    fun aDislikeSaysSoAndNothingElseDoes() {
        val plain = recipes.first { it.mayContain.isEmpty() }
        assertTrue(RecipeFlags.reasons(plain, disliked = false, language = Language.ENGLISH).isEmpty())
        val marked = RecipeFlags.reasons(plain, disliked = true, language = Language.ENGLISH)
        assertTrue(marked.any { it.contains("don't like") })
        assertTrue(RecipeFlags.reasons(plain, disliked = true, language = Language.ARABIC).any { it.contains("ما بتحبيهوش") })
    }

    @Test
    fun aMayContainNamesTheAllergenInHerLanguage() {
        val risky = recipes.first { Allergen.NUTS in it.mayContain }
        val english = RecipeFlags.reasons(risky, disliked = false, language = Language.ENGLISH)
        assertTrue(english.any { it.startsWith("May contain:") && it.contains("Tree nuts") })
        val arabic = RecipeFlags.reasons(risky, disliked = false, language = Language.ARABIC)
        assertTrue(arabic.any { it.contains("مكسرات") })
        assertFalse("Arabic reasons must not leak English allergen names", arabic.any { it.contains("Tree nuts") })
    }

    @Test
    fun bothMarksAppearWhenBothAreTrue() {
        val risky = recipes.first { it.mayContain.isNotEmpty() }
        val both = RecipeFlags.reasons(risky, disliked = true, language = Language.ENGLISH)
        assertTrue(both.size == 2)
    }
}
