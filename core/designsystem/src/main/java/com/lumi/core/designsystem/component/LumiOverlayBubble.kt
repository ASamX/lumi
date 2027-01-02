package com.lumi.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.lumi.domain.model.LumiState

/**
 * The robot as she appears outside the app.
 *
 * The robot is the thing that reads, not the circle: she fills most of the bubble, on the app's own
 * background colour, drawn from the same character the app and the tab bar use so the three never
 * drift apart. It is a still frame, so a bubble sitting on the screen costs no animation.
 */
@Composable
fun LumiOverlayBubble(
    state: LumiState,
    modifier: Modifier = Modifier,
    // True only while she has a line on screen: the robot moves when she is talking and is a still
    // frame the rest of the time, so a bubble sitting on the screen costs no animation.
    animate: Boolean = false,
    // Pressed feedback: it has to look like something that answers a finger.
    pressed: Boolean = false,
    accessory: RobotAccessory = RobotAccessory.NONE,
    palette: RobotPalette = RobotPalette.Default,
    outfit: RobotOutfit = RobotOutfit.NONE
) {
    val press by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        label = "bubble-press"
    )
    Surface(
        modifier = modifier
            .size(64.dp)
            .scale(press),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        shadowElevation = 6.dp,
        tonalElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            LumiRobot(
                state = state,
                size = 58.dp,
                still = !animate,
                palette = palette,
                accessory = accessory,
                outfit = outfit
            )
        }
    }
}
