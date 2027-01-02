package com.lumi.features.home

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lumi.core.designsystem.component.DialableText
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.Language
import com.lumi.domain.safety.SafetyRoute
import com.lumi.domain.usecase.LumiConversationEngine

/**
 * The quiet door to help, one tap from home and one tap from the chat.
 *
 * It exists because the chat's own safety screen reads words, and words are exactly what someone
 * in trouble may not have: a crisis described indirectly, in Arabizi, or as a metaphor does not
 * match a phrase list. This screen asks nothing and matches nothing. It shows the same fixed
 * block the chat shows when a route does match, for the country the phone is in.
 */
@Composable
fun HelpScreen(onBack: () -> Unit) {
    val strings = LocalLumiStrings.current
    val language = if (strings.languageName == "العربية") Language.ARABIC else Language.ENGLISH
    HelpBody(
        language = language,
        country = remember { java.util.Locale.getDefault().country },
        onBack = onBack
    )
}

/** Renders the help door from a fixed language and country, for screenshots and previews. */
@Composable
fun HelpBody(
    language: Language,
    country: String?,
    onBack: () -> Unit = {}
) {
    val arabic = language == Language.ARABIC
    val engine = remember { LumiConversationEngine() }
    val sections = listOf(
        (if (arabic) "لو في خطر عليكي" else "If you are in danger") to SafetyRoute.CRISIS,
        (if (arabic) "ألم أو نزيف شديد" else "Severe pain or bleeding") to SafetyRoute.RED_FLAG,
        (if (arabic) "سؤال طبي أو حمل" else "A medical question or pregnancy") to SafetyRoute.MEDICAL
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = if (arabic) "رجوع" else "Back", onClick = onBack)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = if (arabic) "محتاجة مساعدة دلوقتي؟" else "Need help right now?",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (arabic) {
                "الأرقام دي ثابتة. مش محتاجة تكتبي حاجة، ولا تحكي حاجة، ولا تشرحي إيه اللي حصل."
            } else {
                "These numbers are fixed. You do not have to type anything, explain anything, or say what happened."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        sections.forEach { (heading, route) ->
            Spacer(Modifier.height(16.dp))
            LumiCard {
                Column {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    engine.helpBlock(route, country).forEach { (en, ar) ->
                        DialableText(
                            text = if (arabic) ar else en,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
