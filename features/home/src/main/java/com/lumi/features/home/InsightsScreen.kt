package com.lumi.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.memory.DerivedInsights
import com.lumi.domain.memory.RecurringSymptom
import com.lumi.domain.model.Language
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

/**
 * What keeps coming up, counted when she opens this screen and never stored.
 *
 * The screen says how many distinct days a symptom was reported inside the window. It does not
 * name a cause, it does not mention a cycle phase, and it never turns a count into a trait.
 */
@HiltViewModel
class InsightsViewModel @Inject constructor(
    checkIns: CheckInRepository,
    preferences: PreferencesRepository
) : ViewModel() {

    val recurring: StateFlow<List<RecurringSymptom>> = checkIns.observeAll()
        .map { all -> DerivedInsights.recurringSymptomDays(all, LocalDate.now()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * The language the app is in, read here and not passed in as a default.
     *
     * This screen used to take the language as a parameter defaulted to Arabic, and the route
     * called it without one, so an English app opened an Arabic screen. The destination reads the
     * app's language itself now, which is what every other screen already did.
     */
    val language: StateFlow<Language> = preferences.observe()
        .map { it.language }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Language.ENGLISH)
}

@Composable
fun InsightsScreen(
    onBack: () -> Unit,
    viewModel: InsightsViewModel = hiltViewModel()
) {
    val recurring by viewModel.recurring.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    InsightsContent(recurring = recurring, language = language, onBack = onBack)
}

@Composable
fun InsightsContent(
    recurring: List<RecurringSymptom>,
    language: Language,
    onBack: () -> Unit
) {
    val strings = LocalLumiStrings.current
    val arabic = language == Language.ARABIC
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = if (arabic) "رجوع" else "Back", onClick = onBack)
            Spacer(Modifier.weight(1f))
        }
        Text(
            text = if (arabic) "اللي بيتكرر" else "What keeps coming up",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (arabic) {
                "دي حاجات سجلتيها في آخر ${DerivedInsights.WINDOW_DAYS} يوم. أرقام من اللي كتبتيه، ومش معناها سبب."
            } else {
                "These are things you logged over the last ${DerivedInsights.WINDOW_DAYS} days. Numbers from what you wrote, not a reason for anything."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (recurring.isEmpty()) {
            LumiCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (arabic) "لسه مفيش حاجة اتكررت." else "Nothing has come up repeatedly yet.",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (arabic) {
                            "لما تسجلي نفس الحاجة في تلات أيام مختلفة، هتظهر هنا."
                        } else {
                            "When you log the same thing on three different days, it shows up here."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            recurring.forEach { item ->
                LumiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.symptomName(item.symptom),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (arabic) {
                                "${item.days} أيام من ${DerivedInsights.WINDOW_DAYS}"
                            } else {
                                "${item.days} of ${DerivedInsights.WINDOW_DAYS} days"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (arabic) {
                    "ولو عايزة تمسحي حاجة، مكانها في اللي لومي فاكراه. الأرقام دي بتتكوّن من تسجيلاتك، وبتختفي لما تمسحيها."
                } else {
                    "If you want to delete something, that lives in what Lumi remembers. These counts come from your own check-ins and disappear when you delete them."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Render entry point: fixed counts, no view model. */
@Composable
fun InsightsPreview(recurring: List<RecurringSymptom>, language: Language) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        InsightsContent(recurring = recurring, language = language, onBack = {})
    }
}
