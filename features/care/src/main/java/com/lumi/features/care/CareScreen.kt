package com.lumi.features.care

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lumi.core.designsystem.component.PlaceholderScreen
import com.lumi.core.designsystem.theme.LocalLumiStrings

@Composable
fun CareScreen(modifier: Modifier = Modifier) {
    val strings = LocalLumiStrings.current
    PlaceholderScreen(title = strings.tabCare, body = strings.careComing, modifier = modifier)
}
