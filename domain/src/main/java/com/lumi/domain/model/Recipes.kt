package com.lumi.domain.model

/**
 * The recipe schema, version 2.
 *
 * Version 1 was a name, a reason, a quantity string and free tags. That could not answer the
 * only question that matters before offering food to someone with an allergy: what is in it.
 * This schema answers it from ingredients, and nothing is hand-tagged: an allergen is a property
 * of an ingredient, so a recipe cannot claim to be free of something its ingredients contain.
 */
object RecipeSchema {
    const val VERSION = 2
}

/** The controlled allergen vocabulary. Her profile and the recipes use exactly this list. */
enum class Allergen(val id: String, val nameEn: String, val nameAr: String) {
    DAIRY("dairy", "Milk and dairy", "لبن ومشتقاته"),
    GLUTEN("gluten", "Gluten", "جلوتين"),
    NUTS("nuts", "Tree nuts", "مكسرات"),
    PEANUTS("peanuts", "Peanuts", "فول سوداني"),
    EGGS("eggs", "Eggs", "بيض"),
    SESAME("sesame", "Sesame", "سمسم"),
    SOY("soy", "Soy", "صويا"),
    FISH("fish", "Fish", "سمك"),
    SHELLFISH("shellfish", "Shellfish", "جمبري ومأكولات بحرية"),
    MEAT("meat", "Meat", "لحوم");

    companion object {
        fun fromId(id: String?): Allergen? = entries.firstOrNull { it.id == id }
        /** Free text she typed, mapped onto the controlled list. Unmapped text stays unmapped. */
        fun fromText(text: String?): Allergen? {
            val needle = text?.trim()?.lowercase() ?: return null
            if (needle.isEmpty()) return null
            // Order matters here, and it used to be wrong: "peanut" contains "nut", so the nut
            // branch caught it first and gave a peanut allergy as a tree-nut allergy. The more
            // specific words are tested before the broader ones for that reason.
            return entries.firstOrNull { it.id == needle || it.nameEn.lowercase() == needle } ?: when {
                needle.contains("peanut") || needle.contains("groundnut") ||
                    needle.contains("فول سوداني") || needle.contains("سوداني") -> PEANUTS
                needle.contains("milk") || needle.contains("dairy") || needle.contains("lactose") ||
                    needle.contains("butter") || needle.contains("cream") || needle.contains("yoghurt") ||
                    needle.contains("yogurt") || needle.contains("cheese") ||
                    needle.contains("لبن") || needle.contains("حليب") || needle.contains("جبن") ||
                    needle.contains("زبدة") || needle.contains("قشطة") || needle.contains("زبادي") ||
                    needle.contains("زبديه") -> DAIRY
                needle.contains("gluten") || needle.contains("wheat") || needle.contains("barley") ||
                    needle.contains("قمح") || needle.contains("جلوتين") || needle.contains("دقيق") ||
                    needle.contains("شعير") -> GLUTEN
                needle.contains("shellfish") || needle.contains("shrimp") || needle.contains("prawn") ||
                    needle.contains("جمبري") || needle.contains("جمبرى") -> SHELLFISH
                needle.contains("sesame") || needle.contains("tahini") || needle.contains("سمسم") ||
                    needle.contains("طحينة") || needle.contains("طحينه") -> SESAME
                needle.contains("nut") || needle.contains("almond") || needle.contains("مكسرات") ||
                    needle.contains("لوز") || needle.contains("بندق") || needle.contains("جوز") -> NUTS
                needle.contains("egg") || needle.contains("بيض") -> EGGS
                needle.contains("soy") || needle.contains("صويا") -> SOY
                needle.contains("fish") || needle.contains("سمك") -> FISH
                needle.contains("meat") || needle.contains("لحم") || needle.contains("فراخ") -> MEAT
                else -> null
            }
        }
    }
}

/** What an ingredient is made of, which is where every allergen comes from. */
enum class AnimalOrigin { NONE, DAIRY, EGG, MEAT, FISH }

/**
 * Every ingredient the library can use. An ingredient's allergens are declared once, here, so
 * no recipe can carry a wrong allergen list of its own.
 */
enum class IngredientId(
    val nameEn: String,
    val nameAr: String,
    val allergens: Set<Allergen> = emptySet(),
    val origin: AnimalOrigin = AnimalOrigin.NONE,
    /**
     * What an ingredient may carry without always carrying it: shared lines, chocolate made on
     * the same line as milk. Declared once here, so a recipe can never hand-patch it.
     */
    val mayContain: Set<Allergen> = emptySet()
) {
    MILK("Milk", "لبن", setOf(Allergen.DAIRY), AnimalOrigin.DAIRY),
    BUTTER("Butter", "زبدة", setOf(Allergen.DAIRY), AnimalOrigin.DAIRY),
    CHEESE("White cheese", "جبنة بيضا", setOf(Allergen.DAIRY), AnimalOrigin.DAIRY),
    YOGHURT("Yoghurt", "زبادي", setOf(Allergen.DAIRY), AnimalOrigin.DAIRY),
    CREAM("Cream", "قشطة", setOf(Allergen.DAIRY), AnimalOrigin.DAIRY),
    WHEAT_BREAD("Baladi bread", "عيش بلدي", setOf(Allergen.GLUTEN)),
    PASTA("Pasta", "مكرونة", setOf(Allergen.GLUTEN)),
    FLOUR("Flour", "دقيق", setOf(Allergen.GLUTEN)),
    // Oats are usually cross-contaminated with wheat, and the app offers gluten-free oats as the
    // substitution, so this is declared as a real allergen rather than a maybe.
    OATS("Oats", "شوفان", setOf(Allergen.GLUTEN)),
    RICE("Rice", "رز"),
    LENTILS("Red lentils", "عدس أصفر"),
    CHICKPEAS("Chickpeas", "حمص"),
    FAVA("Fava beans", "فول"),
    ALMONDS("Almonds", "لوز", setOf(Allergen.NUTS)),
    PEANUTS("Peanuts", "فول سوداني", setOf(Allergen.PEANUTS)),
    TAHINI("Tahini", "طحينة", setOf(Allergen.SESAME)),
    SESAME_SEEDS("Sesame seeds", "سمسم", setOf(Allergen.SESAME)),
    HONEY("Honey", "عسل"),
    SUGAR("Sugar", "سكر"),
    EGG("Eggs", "بيض", setOf(Allergen.EGGS), AnimalOrigin.EGG),
    CHICKEN("Chicken", "فراخ", setOf(Allergen.MEAT), AnimalOrigin.MEAT),
    BEEF("Beef", "لحمة", setOf(Allergen.MEAT), AnimalOrigin.MEAT),
    FISH("Fish", "سمك", setOf(Allergen.FISH), AnimalOrigin.FISH),
    SHRIMP("Shrimp", "جمبري", setOf(Allergen.SHELLFISH), AnimalOrigin.FISH),
    SOY_SAUCE("Soy sauce", "صويا صوص", setOf(Allergen.SOY, Allergen.GLUTEN)),
    TOMATO("Tomato", "طماطم"),
    CUCUMBER("Cucumber", "خيار"),
    ONION("Onion", "بصلة"),
    GARLIC("Garlic", "توم"),
    GINGER("Ginger", "زنجبيل"),
    LEMON("Lemon", "ليمون"),
    MINT("Mint", "نعناع"),
    CHAMOMILE("Chamomile", "بابونج"),
    ANISE("Anise", "ينسون"),
    HIBISCUS("Hibiscus", "كركديه"),
    TEA("Tea", "شاي"),
    COFFEE("Coffee", "قهوة"),
    CINNAMON("Cinnamon", "قرفة"),
    CUMIN("Cumin", "كمون"),
    SALT("Salt", "ملح"),
    OIL("Oil", "زيت"),
    OLIVE_OIL("Olive oil", "زيت زيتون"),
    POTATO("Potato", "بطاطس"),
    SWEET_POTATO("Sweet potato", "بطاطا"),
    CARROT("Carrot", "جزراية"),
    PEAS("Peas", "بسلة"),
    SPINACH("Spinach", "سبانخ"),
    BANANA("Banana", "موزة"),
    DATES("Dates", "بلح"),
    APPLE("Apple", "تفاحة"),
    // Made on lines that also run milk and soy: declared as may-contain, not as contains.
    CHOCOLATE("Dark chocolate", "شوكولاتة دارك", emptySet(), AnimalOrigin.NONE, setOf(Allergen.DAIRY, Allergen.SOY, Allergen.NUTS)),
    CORN("Popcorn kernels", "فشار"),
    WATER("Water", "مية"),
    VANILLA("Vanilla", "فانيليا"),
    ORANGE("Orange", "برتقان"),
    STRAWBERRY("Strawberries", "فراولة"),
    HERBS("Green herbs", "خضرة"),
    SPICES("Spices", "بهارات")
}

/** Where an ingredient sits in a shop, so the shopping list can group itself. */
enum class Aisle(val nameEn: String, val nameAr: String) {
    PRODUCE("Fruit and vegetables", "خضار وفاكهة"),
    DAIRY("Dairy", "ألبان"),
    MEAT("Meat and fish", "لحوم وأسماك"),
    PANTRY("Cupboard", "بقالة"),
    SPICE("Spices", "بهارات"),
    OTHER("Other", "حاجات تانية")
}

/** Which part of the shop an ingredient belongs to. */
fun IngredientId.aisle(): Aisle = when (this) {
    IngredientId.MILK, IngredientId.BUTTER, IngredientId.CHEESE,
    IngredientId.YOGHURT, IngredientId.CREAM -> Aisle.DAIRY
    IngredientId.CHICKEN, IngredientId.BEEF, IngredientId.FISH, IngredientId.SHRIMP -> Aisle.MEAT
    IngredientId.TOMATO, IngredientId.CUCUMBER, IngredientId.ONION, IngredientId.GARLIC,
    IngredientId.GINGER, IngredientId.LEMON, IngredientId.MINT, IngredientId.POTATO,
    IngredientId.SWEET_POTATO, IngredientId.CARROT, IngredientId.PEAS, IngredientId.SPINACH,
    IngredientId.BANANA, IngredientId.DATES, IngredientId.APPLE, IngredientId.ORANGE,
    IngredientId.STRAWBERRY, IngredientId.HERBS -> Aisle.PRODUCE
    IngredientId.CINNAMON, IngredientId.CUMIN, IngredientId.SALT, IngredientId.SPICES -> Aisle.SPICE
    // Every remaining ingredient is a cupboard item, and there is no catch-all branch on purpose:
    // a new ingredient without an aisle is a compile error, not a silent trip to the cupboard.
    IngredientId.OIL, IngredientId.OLIVE_OIL, IngredientId.RICE,
    IngredientId.LENTILS, IngredientId.CHICKPEAS, IngredientId.FAVA, IngredientId.ALMONDS,
    IngredientId.PEANUTS, IngredientId.TAHINI, IngredientId.SESAME_SEEDS, IngredientId.HONEY,
    IngredientId.SUGAR, IngredientId.EGG, IngredientId.SOY_SAUCE, IngredientId.WHEAT_BREAD,
    IngredientId.PASTA, IngredientId.FLOUR, IngredientId.OATS, IngredientId.CHOCOLATE,
    IngredientId.CORN, IngredientId.VANILLA, IngredientId.HIBISCUS, IngredientId.CHAMOMILE,
    IngredientId.ANISE, IngredientId.TEA, IngredientId.COFFEE -> Aisle.PANTRY
    IngredientId.WATER -> Aisle.OTHER
}

/** The units a quantity can carry, so a shopping list can add things up later. */
enum class Unit(val en: String, val ar: String) {
    GRAM("g", "جم"),
    MILLILITRE("ml", "مل"),
    TEASPOON("tsp", "معلقة صغيرة"),
    TABLESPOON("tbsp", "معلقة كبيرة"),
    CUP("cup", "كوباية"),
    PIECE("", ""),
    CLOVE("clove", "فص"),
    PINCH("pinch", "رشة"),
    HANDFUL("handful", "حفنة"),
    SLICE("slice", "شريحة")
}

data class RecipeIngredient(
    val id: IngredientId,
    val amount: Double?,
    val unit: Unit?,
    /** Optional ingredients are never assumed present, and their allergens count as may-contain. */
    val optional: Boolean = false
) {
    fun quantity(language: Language): String {
        if (amount == null) {
            val word = when (unit) {
                Unit.PINCH -> if (language == Language.ARABIC) "رشة" else "a pinch"
                Unit.HANDFUL -> if (language == Language.ARABIC) "حفنة" else "a handful"
                else -> if (language == Language.ARABIC) "حسب الرغبة" else "to taste"
            }
            return word
        }
        val number = if (amount % 1.0 == 0.0) amount.toInt().toString() else amount.toString()
        val unitText = when (unit) {
            null, Unit.PIECE -> ""
            else -> if (language == Language.ARABIC) unit.ar else unit.en
        }
        return if (unitText.isEmpty()) number else "$number $unitText"
    }

    fun name(language: Language): String =
        if (language == Language.ARABIC) id.nameAr else id.nameEn
}

/** What to use instead, and why, for one ingredient. */
data class Substitution(
    val forIngredient: IngredientId,
    val replacement: String,
    val replacementAr: String,
    /** The allergens the replacement itself introduces. Re-checked before it is shown. */
    val introduces: Set<Allergen> = emptySet()
) {
    fun text(language: Language): String =
        if (language == Language.ARABIC) replacementAr else replacement
}

/** Nutrition is optional and must say where it came from. No source, no numbers. */
data class Nutrition(val perServing: String, val perServingAr: String, val source: String)

enum class RecipeCategory(val id: String) {
    DRINK("drink"),
    BREAKFAST("breakfast"),
    SNACK("snack"),
    DESSERT("dessert"),
    MAIN("main");

    companion object {
        fun fromId(id: String?): RecipeCategory? = entries.firstOrNull { it.id == id }
    }
}

enum class Temperature { HOT, COLD, ROOM }
enum class Difficulty { EASY, MEDIUM }
enum class Budget { LOW, MEDIUM }

data class Recipe(
    val id: String,
    val schemaVersion: Int = RecipeSchema.VERSION,
    val category: RecipeCategory,
    val temperature: Temperature,
    val titleEn: String,
    val titleAr: String,
    /** What it is like to make and eat. Never a health claim. */
    val whyEn: String,
    val whyAr: String,
    /** A photo, once there is one with a settled licence. Null until then. */
    val imageAsset: String? = null,
    val prepMinutes: Int,
    val cookMinutes: Int,
    val difficulty: Difficulty = Difficulty.EASY,
    val servings: Int,
    val budget: Budget = Budget.LOW,
    val ingredients: List<RecipeIngredient>,
    val stepsEn: List<String>,
    val stepsAr: List<String>,
    val substitutions: List<Substitution> = emptyList(),
    val nutrition: Nutrition? = null,
    val containsCaffeine: Boolean = false,
    /** Things that are not in the ingredient list but may be there in a normal kitchen. */
    val mayContainExtra: Set<Allergen> = emptySet()
) {
    val totalMinutes: Int get() = prepMinutes + cookMinutes

    /** Everything this recipe certainly contains, derived from its required ingredients. */
    val contains: Set<Allergen> get() = ingredients
        .filterNot { it.optional }
        .flatMap { it.id.allergens }
        .toSet()

    /**
     * Everything it may contain: optional ingredients, whatever an ingredient declares as a
     * may-contain, and anything a recipe used to hand-patch. Derived, so the next "this one is
     * probably fine" cannot be written into a recipe by hand.
     */
    val mayContain: Set<Allergen> get() = (
        ingredients.flatMap { line -> line.id.allergens + line.id.mayContain }.toSet() +
            ingredients.filter { it.optional }.flatMap { it.id.allergens }.toSet() +
            mayContainExtra
        ) - contains

    /** True when the data is complete enough to judge. Incomplete data never passes a filter. */
    val dataComplete: Boolean
        get() = schemaVersion == RecipeSchema.VERSION &&
            ingredients.isNotEmpty() &&
            stepsEn.isNotEmpty() &&
            stepsAr.isNotEmpty()

    fun title(language: Language): String = if (language == Language.ARABIC) titleAr else titleEn
    fun why(language: Language): String = if (language == Language.ARABIC) whyAr else whyEn
    fun steps(language: Language): List<String> = if (language == Language.ARABIC) stepsAr else stepsEn
    fun uses(ids: Set<IngredientId>): Int = ingredients.count { it.id in ids }
}
