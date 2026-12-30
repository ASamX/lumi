package com.lumi.features.lumi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lumi.core.designsystem.component.EstimateBadge
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.LumiState

@Composable
fun LumiScreen(modifier: Modifier = Modifier) {
    val strings = LocalLumiStrings.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LumiRobot(state = LumiState.IDLE, size = 200.dp)
        Spacer(Modifier.height(18.dp))
        Text(text = strings.tabLumi, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.lumiComing,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        EstimateBadge(text = strings.comingSoon)
    }
}
