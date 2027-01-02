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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.domain.care.CareNeed
import com.lumi.domain.care.PlanAction
import com.lumi.domain.care.TakeCarePlans
import com.lumi.domain.model.Language

/**
 * Screen 16: Take Care of Me.
 *
 * She picks what she needs, and Lumi answers with two or three actions. Each one says why it was
 * suggested, how to do it, how long it takes and what to do instead, so she can decline it without
 * having to argue. "Different suggestions" moves the plan along instead of repeating it.
 */
private data class NeedLabel(val need: CareNeed, val ar: String, val en: String)

private val needs = listOf(
    NeedLabel(CareNeed.PAIN, "وجع", "I'm in pain"),
    NeedLabel(CareNeed.SAD, "زعلانة", "I'm sad"),
    NeedLabel(CareNeed.STRESSED, "متوترة", "I'm stressed"),
    NeedLabel(CareNeed.TIRED, "تعبانة", "I'm tired"),
    NeedLabel(CareNeed.CANT_SLEEP, "مش قادرة أنام", "I can't sleep"),
    NeedLabel(CareNeed.BORED, "زهقانة", "I'm bored"),
    NeedLabel(CareNeed.COMPANY, "محتاجة حد", "I need company")
)

@Composable
fun TakeCareScreen(
    language: Language,
    onBack: () -> Unit,
    onOpenChat: () -> Unit = {}
) {
    val arabic = language == Language.ARABIC
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var variant by rememberSaveable { mutableStateOf(0) }
    var finished by remember { mutableStateOf(setOf<String>()) }
    val need = needs.firstOrNull { it.need.name == selected }?.need
    val plan = need?.let { TakeCarePlans.plan(it, variant) }.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = if (arabic) "رجوع" else "Back", onClick = onBack)
            Spacer(Modifier.weight(1f))
        }
        Text(
            text = if (arabic) "محتاجة إيه دلوقتي؟" else "What do you need right now?",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (arabic) {
                "اختاري واحدة، وأنا أرتّبلك خطة صغيرة. تقدري تسيبي أي حاجة منها."
            } else {
                "Pick one and I'll put a small plan together. You can leave any of it."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // The seven choices, as chips she can tap.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            needs.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { label ->
                        val isSelected = selected == label.need.name
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    selected = label.need.name
                                    variant = 0
                                    finished = emptySet()
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ) {
                            Text(
                                text = if (arabic) label.ar else label.en,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (need != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (arabic) "خطة صغيرة" else "A little plan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            plan.forEachIndexed { index, action ->
                PlanCard(
                    index = index + 1,
                    action = action,
                    arabic = arabic,
                    done = action.id in finished,
                    onDone = { finished = finished + action.id },
                    onSkip = { finished = finished + action.id },
                    onOpenChat = onOpenChat
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                LumiSecondaryButton(
                    text = if (arabic) "اقتراحات تانية" else "Different suggestions",
                    onClick = { variant += 1 },
                    modifier = Modifier.weight(1f)
                )
                if (need == CareNeed.COMPANY) {
                    LumiPrimaryButton(
                        text = if (arabic) "افتحي الشات" else "Open the chat",
                        onClick = onOpenChat,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanCard(
    index: Int,
    action: PlanAction,
    arabic: Boolean,
    done: Boolean,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    onOpenChat: () -> Unit
) {
    LumiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$index. " + if (arabic) action.titleAr else action.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (arabic) "${action.minutes} دقايق" else "${action.minutes} min",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // Why it is here, then how, then what to do instead.
            Text(
                text = if (arabic) action.whyAr else action.whyEn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (arabic) action.howAr else action.howEn,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = (if (arabic) "ولو مش نافع: " else "If not: ") +
                    (if (arabic) action.alternativeAr else action.alternativeEn),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (done) {
                    Text(
                        text = if (arabic) "تم" else "Done",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    LumiTextButton(text = if (arabic) "تم" else "Done", onClick = onDone)
                    LumiTextButton(text = if (arabic) "تخطي" else "Skip", onClick = onSkip)
                }
            }
        }
    }
}

/** Render entry point: a plan already on screen, no view model. */
@Composable
fun TakeCarePreview(language: Language, need: CareNeed = CareNeed.STRESSED) {
    val arabic = language == Language.ARABIC
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (arabic) "محتاجة إيه دلوقتي؟" else "What do you need right now?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (arabic) {
                    "اختاري واحدة، وأنا أرتّبلك خطة صغيرة. تقدري تسيبي أي حاجة منها."
                } else {
                    "Pick one and I'll put a small plan together. You can leave any of it."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = (if (arabic) "خطة صغيرة · " else "A little plan · ") +
                    (if (arabic) needs.first { it.need == need }.ar else needs.first { it.need == need }.en),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            TakeCarePlans.plan(need, 0).forEachIndexed { index, action ->
                PlanCard(
                    index = index + 1,
                    action = action,
                    arabic = arabic,
                    done = index == 0,
                    onDone = {},
                    onSkip = {},
                    onOpenChat = {}
                )
            }
        }
    }
}

/** The screen with its language, for navigation. */
@Composable
fun TakeCareScreenHost(
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    viewModel: CareViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    TakeCareScreen(language = language, onBack = onBack, onOpenChat = onOpenChat)
}
