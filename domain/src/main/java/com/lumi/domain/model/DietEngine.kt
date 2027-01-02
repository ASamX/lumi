package com.lumi.domain.model

/** A diet she has chosen. Every one of these is decided from ingredients, never from a tag. */
enum class Diet(val id: String, val nameEn: String, val nameAr: String) {
    VEGETARIAN("vegetarian", "Vegetarian", "نباتي"),
    VEGAN("vegan", "Vegan", "نباتي تمامًا"),
    DAIRY_FREE("dairy-free", "No dairy", "من غير ألبان"),
    GLUTEN_FREE("gluten-free", "No gluten", "من غير جلوتين");

    companion object {
        fun fromId(id: String?): Diet? = entries.firstOrNull { it.id == id }
        fun fromText(text: String?): Diet? {
            val needle = text?.trim()?.lowercase() ?: return null
            return entries.firstOrNull { it.id == needle } ?: when {
                needle.contains("vegan") || needle.contains("نباتي تمام") -> VEGAN
                needle.contains("vegetarian") || needle.contains("نباتي") -> VEGETARIAN
                needle.contains("dairy") || needle.contains("ألبان") -> DAIRY_FREE
                needle.contains("gluten") || needle.contains("جلوتين") -> GLUTEN_FREE
                else -> null
            }
        }
    }
}

/**
 * Her allergy profile, in the same vocabulary as the recipes.
 *
 * Free text is kept, and never quietly dropped: text we could not map still takes part in
 * filtering, and text that could not be checked at all is reported rather than ignored.
 */
data class AllergyProfile(
    val allergens: Set<Allergen> = emptySet(),
    /** What she typed that did not map onto the controlled list. */
    val unconfirmed: List<String> = emptyList()
) {
    val hasDeclared: Boolean get() = allergens.isNotEmpty() || unconfirmed.isNotEmpty()

    companion object {
        fun from(vararg texts: String?): AllergyProfile {
            val mapped = mutableSetOf<Allergen>()
            val left = mutableListOf<String>()
            texts.filterNotNull()
                .flatMap { it.split(',', '،', '؛', ';', '/', '\n') }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { token ->
                    val allergen = Allergen.fromText(token)
                    if (allergen != null) mapped += allergen else left += token
                }
            return AllergyProfile(mapped, left.distinct())
        }
    }
}

/**
 * The one place that decides whether a recipe may be offered to her.
 *
 * It fails closed in both directions: incomplete recipe data is refused to anyone with a
 * declared allergy, and an allergen that may be present is treated as present. A "may contain"
 * is not a licence to offer it to someone who has told us it makes her ill.
 */
object DietEngine {

    fun reasons(recipe: Recipe, profile: AllergyProfile, diets: Set<Diet>): List<String> {
        val out = mutableListOf<String>()
        if (profile.hasDeclared && !recipe.dataComplete) {
            out += "incomplete data, so it cannot be checked against her allergies"
        }
        profile.allergens.forEach { allergen ->
            if (allergen in recipe.contains) out += "contains ${allergen.id}"
            else if (allergen in recipe.mayContain) out += "may contain ${allergen.id}"
        }
        profile.unconfirmed.forEach { raw ->
            val mapped = Allergen.fromText(raw)
            if (mapped != null) {
                if (mapped in recipe.contains || mapped in recipe.mayContain) out += "matches '$raw'"
            } else {
                val needle = raw.lowercase()
                val hit = recipe.ingredients.any {
                    it.id.nameEn.lowercase().contains(needle) || it.id.nameAr.contains(raw)
                }
                if (hit) out += "an ingredient matches '$raw'"
            }
        }
        diets.forEach { diet ->
            if (!fitsDiet(recipe, diet)) out += "not ${diet.id}"
        }
        return out
    }

    fun allowed(recipe: Recipe, profile: AllergyProfile, diets: Set<Diet>): Boolean =
        reasons(recipe, profile, diets).isEmpty()

    /**
     * Diets are read off the ingredients. Optional ingredients count too: a recipe that suggests
     * cheese as an optional extra is not a vegan recipe.
     */
    fun fitsDiet(recipe: Recipe, diet: Diet): Boolean = when (diet) {
        Diet.VEGETARIAN -> recipe.ingredients.none {
            it.id.origin == AnimalOrigin.MEAT || it.id.origin == AnimalOrigin.FISH
        }
        Diet.VEGAN -> recipe.ingredients.none {
            it.id.origin != AnimalOrigin.NONE || it.id == IngredientId.HONEY
        }
        Diet.DAIRY_FREE -> Allergen.DAIRY !in recipe.contains && Allergen.DAIRY !in recipe.mayContain
        Diet.GLUTEN_FREE -> Allergen.GLUTEN !in recipe.contains && Allergen.GLUTEN !in recipe.mayContain
    }

    /**
     * The allergies this app cannot check against a recipe, in her own words.
     *
     * The caller has to say so on screen: an empty result from [allowed] must never be read as
     * "checked and safe" for something outside the ten allergens.
     */
    fun unchecked(profile: AllergyProfile): List<String> = profile.unconfirmed

    /** A substitution is only offered if it does not introduce an allergen she has declared. */
    fun substitutionAllowed(substitution: Substitution, profile: AllergyProfile): Boolean =
        substitution.introduces.none { it in profile.allergens }
}

/** The name the rest of the app already uses. It delegates, so there is one filter, not two. */
object RecipeFilter {

    fun matches(recipe: Recipe, profile: AllergyProfile, dietary: Set<String>): Boolean {
        val diets = dietary.mapNotNull { Diet.fromId(it) ?: Diet.fromText(it) }.toSet()
        return DietEngine.allowed(recipe, profile, diets)
    }

    fun matches(recipe: Recipe, allergenKeys: Set<String>, dietary: Set<String>): Boolean =
        matches(recipe, AllergyProfile.from(allergenKeys.joinToString(",")), dietary)
}
