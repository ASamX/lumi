package com.lumi.features.nourish

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.Aisle
import com.lumi.domain.model.Language
import com.lumi.domain.model.Unit as MeasureUnit
import com.lumi.domain.model.aisle
import com.lumi.domain.repository.ShoppingItem
import com.lumi.domain.repository.ShoppingListRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShoppingUiState(
    val language: Language = Language.ENGLISH,
    val items: List<ShoppingItem> = emptyList()
) {
    fun grouped(): List<Pair<Aisle, List<ShoppingItem>>> = Aisle.entries
        .map { aisle -> aisle to items.filter { it.ingredient.aisle() == aisle } }
        .filter { it.second.isNotEmpty() }
}

@HiltViewModel
class ShoppingListViewModel @Inject constructor(
    private val shoppingList: ShoppingListRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    val state: StateFlow<ShoppingUiState> = combine(
        shoppingList.observe(),
        preferencesRepository.observe()
    ) { items, prefs ->
        ShoppingUiState(language = prefs.language, items = items)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingUiState())

    fun toggle(item: ShoppingItem) {
        viewModelScope.launch { shoppingList.toggle(item.ingredient) }
    }

    fun clearPurchased() {
        viewModelScope.launch { shoppingList.clearPurchased() }
    }
}

@Composable
fun ShoppingListScreen(onBack: () -> Unit, viewModel: ShoppingListViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShoppingListBody(
        state = state,
        onBack = onBack,
        onToggle = viewModel::toggle,
        onClearPurchased = viewModel::clearPurchased
    )
}

@Composable
fun ShoppingListPreview(state: ShoppingUiState) {
    ShoppingListBody(state = state, onBack = {}, onToggle = {}, onClearPurchased = {})
}

@Composable
private fun ShoppingListBody(
    state: ShoppingUiState,
    onBack: () -> Unit,
    onToggle: (ShoppingItem) -> Unit,
    onClearPurchased: () -> Unit
) {
    val strings = LocalLumiStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        LumiTextButton(text = strings.backLabel, onClick = onBack)
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.shoppingTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(16.dp))

        if (state.items.isEmpty()) {
            Text(
                text = strings.shoppingEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            state.grouped().forEach { (aisle, items) ->
                Text(
                    text = if (state.language == Language.ARABIC) aisle.nameAr else aisle.nameEn,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(6.dp))
                LumiCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = item.checked, onCheckedChange = { onToggle(item) })
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (state.language == Language.ARABIC) {
                                        item.ingredient.nameAr
                                    } else {
                                        item.ingredient.nameEn
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (item.checked) {
                                        TextDecoration.LineThrough
                                    } else {
                                        TextDecoration.None
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = amountText(item, state.language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.height(8.dp))
            LumiSecondaryButton(
                text = strings.shoppingClearPurchased,
                onClick = onClearPurchased,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun amountText(item: ShoppingItem, language: Language): String {
    val amount = item.amount
    if (amount == null) return ""
    val number = if (amount % 1.0 == 0.0) amount.toInt().toString() else amount.toString()
    val unit = item.unit ?: MeasureUnit.PIECE
    return when (unit) {
        MeasureUnit.PIECE -> number
        else -> "$number " + if (language == Language.ARABIC) unit.ar else unit.en
    }
}
