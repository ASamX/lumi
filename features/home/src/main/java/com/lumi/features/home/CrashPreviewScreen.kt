package com.lumi.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.domain.model.Language

/**
 * Exactly what the crash file holds, before anything leaves the phone.
 *
 * She reads the same text the share sheet will carry: the trace, with her words, names, numbers
 * and the paths inside her storage taken out. Nothing is sent from here by itself, and the
 * buttons say so.
 */
@Composable
fun CrashPreviewScreen(
    onShare: (String) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    viewModel: CrashPreviewViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val arabic = state.language == Language.ARABIC
    val text = state.crashText

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LumiTextButton(text = if (arabic) "رجوع" else "Back", onClick = onBack)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (arabic) "ملف العطل" else "The crash file",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (arabic) {
                    "ده كل اللي في الملف. مفيش حاجة بتتبعت لوحدها."
                } else {
                    "This is everything in the file. Nothing is sent on its own."
                },
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (arabic) {
                    "لو ضغطتي إرسال، التليفون بيسألك تبعتي الملف فين. كلامك وملاحظاتك ومسارات الملفات مش موجودين فيه."
                } else {
                    "If you tap share, your phone asks where it goes. Your words, notes and file paths are not in it."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            if (text.isBlank()) {
                LumiCard {
                    Text(
                        text = if (arabic) {
                            "مفيش عطل محفوظ دلوقتي. لما التطبيق يقفل، التفاصيل بتتحفظ هنا."
                        } else {
                            "No crash is saved right now. When the app closes on its own, the details are kept here."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp)
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(14.dp))
                LumiPrimaryButton(
                    text = if (arabic) "ابعتي الملف" else "Share the file",
                    onClick = { onShare(text) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LumiSecondaryButton(
                    text = if (arabic) "امسحي الملف" else "Delete the file",
                    onClick = {
                        viewModel.delete()
                        onDelete()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
