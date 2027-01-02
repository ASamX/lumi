package com.lumi.domain.model

/**
 * Why a recipe is marked on the card, in her words.
 *
 * A card that is quietly moved to the end of the list, or that carries an ingredient that may be
 * there, has to say why. A mark without a reason is a mystery she has to guess at, and guessing is
 * exactly what an allergy app must never ask of her.
 */
object RecipeFlags {

    /** Everything the card should say about this recipe, in the order it matters. */
    fun reasons(recipe: Recipe, disliked: Boolean, language: Language): List<String> {
        val arabic = language == Language.ARABIC
        val out = mutableListOf<String>()
        if (disliked) {
            out += if (arabic) "إنتي قلتيللي إنك ما بتحبيهوش." else "You said you don't like this one."
        }
        val mayContain = recipe.mayContain
        if (mayContain.isNotEmpty()) {
            val names = mayContain
                .sortedBy { it.nameEn }
                .joinToString(if (arabic) "، " else ", ") { if (arabic) it.nameAr else it.nameEn }
            out += if (arabic) "ممكن يكون فيه: $names" else "May contain: $names"
        }
        return out
    }
}
