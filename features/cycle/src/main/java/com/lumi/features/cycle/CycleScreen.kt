package com.lumi.features.cycle

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lumi.core.designsystem.component.PlaceholderScreen
import com.lumi.core.designsystem.theme.LocalLumiStrings

@Composable
fun CycleScreen(modifier: Modifier = Modifier) {
    val strings = LocalLumiStrings.current
    PlaceholderScreen(title = strings.tabCycle, body = strings.cycleComing, modifier = modifier)
}
