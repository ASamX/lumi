package com.lumi.data.repository

import android.content.Context
import com.lumi.data.nourish.NourishLibrary
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.Recipe
import com.lumi.domain.model.AllergyProfile
import com.lumi.domain.model.RecipeFilter
import com.lumi.domain.model.NourishKind
import com.lumi.domain.model.UserPreferences
import com.lumi.domain.repository.NourishRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NourishRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : NourishRepository {

    private val cached: List<NourishItem> by lazy { load() }

    override fun library(): List<NourishItem> = cached

    override fun recipes(preferences: UserPreferences): List<Recipe> {
        // One profile, built in the same vocabulary as the recipes, and one engine that decides.
        val profile = AllergyProfile.from(preferences.allergies)
        return NourishLibrary.recipes.filter { recipe ->
            RecipeFilter.matches(recipe, profile, preferences.dietary)
        }
    }

    override fun recipe(id: String, preferences: UserPreferences): Recipe? =
        recipes(preferences).firstOrNull { it.id == id }

    private fun load(): List<NourishItem> = runCatching {
        val json = context.assets.open("nourish/library.json").bufferedReader().use { it.readText() }
        val array = JSONObject(json).getJSONArray("items")
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            NourishItem(
                id = item.getString("id"),
                kind = if (item.getString("kind") == "DRINK") NourishKind.DRINK else NourishKind.FOOD,
                nameEn = item.getString("nameEn"),
                nameAr = item.getString("nameAr"),
                whyEn = item.getString("whyEn"),
                whyAr = item.getString("whyAr"),
                quantityEn = item.getString("quantityEn"),
                quantityAr = item.getString("quantityAr")
            )
        }
    }.getOrDefault(emptyList())
}
