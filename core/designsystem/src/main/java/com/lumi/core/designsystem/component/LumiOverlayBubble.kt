package com.lumi.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lumi.domain.model.LumiState

/**
 * The robot as she appears outside the app: a small round bubble with the same character the
 * app draws, frozen in a still frame so a bubble sitting on the screen costs no animation.
 */
@Composable
fun LumiOverlayBubble(
    state: LumiState,
    modifier: Modifier = Modifier,
    accessory: RobotAccessory = RobotAccessory.NONE,
    palette: RobotPalette = RobotPalette.Default,
    outfit: RobotOutfit = RobotOutfit.NONE
) {
    Surface(
        modifier = modifier.size(72.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        shadowElevation = 8.dp,
        tonalElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            LumiRobot(state = state, size = 62.dp, still = true, palette = palette, accessory = accessory, outfit = outfit)
        }
    }
}
