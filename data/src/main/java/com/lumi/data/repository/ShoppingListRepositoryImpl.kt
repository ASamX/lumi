package com.lumi.data.repository

import com.lumi.data.local.prefs.PreferencesDataSource
import com.lumi.domain.model.IngredientId
import com.lumi.domain.model.Recipe
import com.lumi.domain.model.Unit
import com.lumi.domain.repository.ShoppingItem
import com.lumi.domain.repository.ShoppingListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The shopping list, kept on the phone.
 *
 * Adding a recipe merges its ingredients into the list: the same ingredient in the same unit is
 * added together, and a different unit stays a separate line, because 200 ml and two spoons
 * cannot be added without a conversion the app does not claim to know.
 */
@Singleton
class ShoppingListRepositoryImpl @Inject constructor(
    private val dataSource: PreferencesDataSource
) : ShoppingListRepository {

    override fun observe(): Flow<List<ShoppingItem>> = dataSource.data
        .map { prefs -> decodeAll(prefs[PreferencesDataSource.SHOPPING_LIST] ?: emptySet()) }

    override suspend fun addFrom(recipe: Recipe) {
        val lines = currentLines().toMutableList()
        recipe.ingredients.forEach { ingredient ->
            val index = lines.indexOfFirst {
                it.ingredient == ingredient.id && it.unit == ingredient.unit
            }
            if (index >= 0) {
                val existing = lines[index]
                // Local values, because these come from another module and cannot be smart cast.
                val alreadyThere = existing.amount
                val adding = ingredient.amount
                val total = if (alreadyThere != null && adding != null) {
                    alreadyThere + adding
                } else {
                    alreadyThere ?: adding
                }
                lines[index] = existing.copy(amount = total)
            } else {
                lines += ShoppingItem(ingredient.id, ingredient.amount, ingredient.unit)
            }
        }
        write(lines)
    }

    override suspend fun toggle(ingredient: IngredientId) {
        write(currentLines().map {
            if (it.ingredient == ingredient) it.copy(checked = !it.checked) else it
        })
    }

    override suspend fun clearPurchased() {
        write(currentLines().filterNot { it.checked })
    }

    override suspend fun clear() {
        write(emptyList())
    }

    private suspend fun currentLines(): List<ShoppingItem> {
        val stored = dataSource.data.first()[PreferencesDataSource.SHOPPING_LIST] ?: emptySet()
        return decodeAll(stored)
    }

    private suspend fun write(lines: List<ShoppingItem>) {
        dataSource.edit { prefs ->
            prefs[PreferencesDataSource.SHOPPING_LIST] = lines.map { encode(it) }.toSet()
        }
    }

    private fun decodeAll(stored: Set<String>): List<ShoppingItem> =
        stored.mapNotNull { decode(it) }.sortedWith(
            compareBy({ it.ingredient.ordinal }, { it.unit?.ordinal ?: -1 })
        )

    private fun encode(item: ShoppingItem): String =
        "${item.ingredient.name}|${item.amount ?: ""}|${item.unit?.name ?: ""}|${if (item.checked) 1 else 0}"

    private fun decode(line: String): ShoppingItem? {
        val parts = line.split("|")
        if (parts.size != 4) return null
        val ingredient = runCatching { IngredientId.valueOf(parts[0]) }.getOrNull() ?: return null
        val amount = parts[1].takeIf { it.isNotBlank() }?.toDoubleOrNull()
        val unit = parts[2].takeIf { it.isNotBlank() }
            ?.let { name -> runCatching { Unit.valueOf(name) }.getOrNull() }
        return ShoppingItem(ingredient, amount, unit, parts[3] == "1")
    }
}
