package com.lumi.data.repository

import android.content.Context
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.NourishKind
import com.lumi.domain.model.UserPreferences
import com.lumi.domain.repository.NourishRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NourishRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : NourishRepository {

    private val cached: List<NourishItem> by lazy { load() }

    override fun library(): List<NourishItem> = cached

    override fun suggestion(preferences: UserPreferences, date: LocalDate): NourishItem? {
        val allergies = allergenKeys(preferences.allergies)
        val dietary = preferences.dietary.map { it.lowercase() }.toSet()

        val allowed = cached.filter { item ->
            if (item.id in preferences.dislikedIds) return@filter false
            if (allergies.any { it in item.allergenKeys }) return@filter false
            if (dietary.contains("vegan") && item.allergenKeys.any { it in ANIMAL_PRODUCTS }) return@filter false
            if (dietary.contains("vegetarian") && item.allergenKeys.any { it in MEAT_AND_FISH }) return@filter false
            if (dietary.contains("dairy-free") && "dairy" in item.allergenKeys) return@filter false
            if (dietary.contains("gluten-free") && "gluten" in item.allergenKeys) return@filter false
            true
        }

        if (allowed.isEmpty()) return null

        val favourites = allowed.filter { it.id in preferences.favouriteIds }
        val pool = if (favourites.isNotEmpty() && date.toEpochDay() % 3L != 0L) favourites else allowed
        val index = Math.floorMod(date.toEpochDay(), pool.size.toLong()).toInt()
        return pool[index]
    }

    /**
     * Free text from her, in either language, mapped onto the ingredient keys the library uses.
     * Anything we do not recognise is kept as a plain token and still checked against the tags.
     */
    private fun allergenKeys(text: String): Set<String> {
        val tokens = text.lowercase()
            .split(',', '،', ' ', '؛', ';', '/', '\\')
            .map { it.trim() }
            .filter { it.length > 2 }
        val keys = mutableSetOf<String>()
        tokens.forEach { token ->
            val mapped = SYNONYMS.entries.firstOrNull { token.contains(it.key) }?.value
            keys.add(mapped ?: token)
        }
        return keys
    }

    private fun load(): List<NourishItem> = runCatching {
        val json = context.assets.open("nourish/library.json").bufferedReader().use { it.readText() }
        val array = JSONObject(json).getJSONArray("items")
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val tags = item.getJSONArray("tags")
            NourishItem(
                id = item.getString("id"),
                kind = if (item.getString("kind") == "DRINK") NourishKind.DRINK else NourishKind.FOOD,
                nameEn = item.getString("nameEn"),
                nameAr = item.getString("nameAr"),
                whyEn = item.getString("whyEn"),
                whyAr = item.getString("whyAr"),
                quantityEn = item.getString("quantityEn"),
                quantityAr = item.getString("quantityAr"),
                tags = (0 until tags.length()).map { tags.getString(it) }
            )
        }
    }.getOrDefault(emptyList())

    private val NourishItem.allergenKeys: Set<String>
        get() = (tags + nameEn.lowercase() + nameAr).toSet()

    private companion object {
        val ANIMAL_PRODUCTS = setOf("dairy", "honey", "egg", "meat", "fish")
        val MEAT_AND_FISH = setOf("meat", "fish")

        val SYNONYMS = mapOf(
            "peanut" to "peanut", "فول سوداني" to "peanut",
            "nut" to "nut", "مكسرات" to "nut", "لوز" to "nut", "بندق" to "nut",
            "milk" to "dairy", "dairy" to "dairy", "لبن" to "dairy", "حليب" to "dairy", "جبن" to "dairy", "زبادي" to "dairy",
            "egg" to "egg", "بيض" to "egg",
            "gluten" to "gluten", "wheat" to "gluten", "قمح" to "gluten", "جلوتين" to "gluten", "شوفان" to "gluten",
            "honey" to "honey", "عسل" to "honey",
            "fish" to "fish", "سمك" to "fish", "جمبري" to "fish", "shellfish" to "fish", "seafood" to "fish",
            "meat" to "meat", "لحمة" to "meat", "فراخ" to "meat", "chicken" to "meat",
            "soy" to "soy", "صويا" to "soy"
        )
    }
}
