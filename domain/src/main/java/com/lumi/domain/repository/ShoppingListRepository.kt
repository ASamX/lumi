package com.lumi.domain.repository

import com.lumi.domain.model.IngredientId
import com.lumi.domain.model.Recipe
import com.lumi.domain.model.Unit
import kotlinx.coroutines.flow.Flow

/** One line on the shopping list. Lines with the same ingredient and unit are added together. */
data class ShoppingItem(
    val ingredient: IngredientId,
    val amount: Double?,
    val unit: Unit?,
    val checked: Boolean = false
)

interface ShoppingListRepository {
    fun observe(): Flow<List<ShoppingItem>>
    suspend fun addFrom(recipe: Recipe)
    suspend fun toggle(ingredient: IngredientId)
    suspend fun clearPurchased()
    suspend fun clear()
}
