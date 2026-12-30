package com.lumi.features.nourish

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lumi.core.designsystem.component.PlaceholderScreen
import com.lumi.core.designsystem.theme.LocalLumiStrings

@Composable
fun NourishScreen(modifier: Modifier = Modifier) {
    val strings = LocalLumiStrings.current
    PlaceholderScreen(title = strings.tabNourish, body = strings.nourishComing, icon = Icons.Rounded.LocalCafe, modifier = modifier)
}
