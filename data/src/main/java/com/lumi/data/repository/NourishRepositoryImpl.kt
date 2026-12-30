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
        val allergyTokens = preferences.allergies
            .split(',', '،', ' ')
            .map { it.trim().lowercase() }
            .filter { it.length > 2 }

        val dietary = preferences.dietary.map { it.lowercase() }

        val allowed = cached.filter { item ->
            if (item.id in preferences.dislikedIds) return@filter false
            val haystack = (listOf(item.nameEn, item.nameAr) + item.tags).joinToString(" ").lowercase()
            if (allergyTokens.any { haystack.contains(it) }) return@filter false
            if (dietary.contains("vegan") && item.tags.any { it in VEGAN_EXCLUDED }) return@filter false
            if (dietary.contains("dairy-free") && "dairy" in item.tags) return@filter false
            if (dietary.contains("gluten-free") && "gluten" in item.tags) return@filter false
            true
        }

        if (allowed.isEmpty()) return null

        val favourites = allowed.filter { it.id in preferences.favouriteIds }
        val pool = if (favourites.isNotEmpty() && date.toEpochDay() % 3L != 0L) favourites else allowed
        val index = Math.floorMod(date.toEpochDay(), pool.size.toLong()).toInt()
        return pool[index]
    }

    private fun load(): List<NourishItem> = runCatching {
        val json = context.assets.open("nourish/library.json").bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val array = root.getJSONArray("items")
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

    private companion object {
        val VEGAN_EXCLUDED = setOf("dairy", "honey", "egg")
    }
}
