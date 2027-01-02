package com.lumi.features.care

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.domain.model.Language
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Screen 15: self-care home.
 *
 * Six doors, and nothing behind them that promises a cure: Take Care of Me, Relaxation, Sleep,
 * Gentle movement, her own comfort kit, and the journal. Each card says what it is in one line,
 * so she can pick without opening anything.
 */
data class CareSection(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val bodyAr: String,
    val bodyEn: String,
    val icon: ImageVector
)

private val sections = listOf(
    CareSection(
        id = "take-care",
        titleAr = "محتاجة إيه دلوقتي؟",
        titleEn = "What do you need right now?",
        bodyAr = "اختاري من ست حاجات، وأنا أرتّبلك خطة صغيرة.",
        bodyEn = "Tell me what you need right now and I'll put a small plan together.",
        icon = Icons.Rounded.Favorite
    ),
    CareSection(
        id = "relax",
        titleAr = "هدوء",
        titleEn = "Relaxation",
        bodyAr = "تمرين تنفس أو حاجة هادية تعمليها في دقايق.",
        bodyEn = "A breathing exercise, or something calm you can do in minutes.",
        icon = Icons.Rounded.SelfImprovement
    ),
    CareSection(
        id = "comfort",
        titleAr = "صندوق راحتك",
        titleEn = "Your comfort kit",
        bodyAr = "الحاجات اللي بتريحك إنتي، مكتوبة في مكان واحد.",
        bodyEn = "The things that comfort you, kept in one place.",
        icon = Icons.Rounded.Spa
    ),
    CareSection(
        id = "visit",
        titleAr = "قبل زيارة الدكتورة",
        titleEn = "Before a doctor's visit",
        bodyAr = "الأسئلة اللي عايزة تسأليها، وملاحظات بعد الزيارة، والملخص اللي توريه للدكتورة.",
        bodyEn = "The questions you want to ask, notes afterwards, and the summary to show your doctor.",
        icon = Icons.Rounded.Description
    ),
    CareSection(
        id = "library",
        titleAr = "المكتبة",
        titleEn = "The library",
        bodyAr = "مقالات متأكدة من مصادر صحة عامة، وتاريخ كل واحدة مكتوب.",
        bodyEn = "Articles checked against public health sources, each with its date.",
        icon = Icons.Rounded.MenuBook
    ),
    CareSection(
        id = "journal",
        titleAr = "اليوميات",
        titleEn = "Journal",
        bodyAr = "اكتبي اللي في دماغك. ده ليكي لوحدك.",
        bodyEn = "Write down what is on your mind. It stays yours.",
        icon = Icons.Rounded.EditNote
    )
)

/** The screen speaks whichever language the app is in. */
@HiltViewModel
class CareViewModel @Inject constructor(
    preferences: PreferencesRepository
) : ViewModel() {
    val language: StateFlow<Language> = preferences.observe()
        .map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Language.ARABIC)
}

@Composable
fun CareScreen(
    onOpenSection: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CareViewModel = hiltViewModel()
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    CareBody(language = language, onOpenSection = onOpenSection, modifier = modifier)
}

@Composable
fun CareBody(
    language: Language,
    onOpenSection: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val arabic = language == Language.ARABIC
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (arabic) "خدي بالك من نفسك" else "Taking care of yourself",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (arabic) {
                "حاجات صغيرة، وإنتي تختاري. مفيش حاجة إجبارية هنا."
            } else {
                "Small things, and you choose. Nothing here is compulsory."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        sections.forEach { section ->
            LumiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSection(section.id) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (arabic) section.titleAr else section.titleEn,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (arabic) section.bodyAr else section.bodyEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/** Render entry point: the screen with no navigation. */
@Composable
fun CarePreview(language: Language) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CareBody(language = language)
    }
}
