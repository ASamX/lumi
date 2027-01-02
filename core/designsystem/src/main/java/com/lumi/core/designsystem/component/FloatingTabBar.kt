package com.lumi.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One destination in the bar: where it goes, its icon, the word under it and the icon's size. */
data class FloatingTab(
    val route: String,
    val icon: ImageVector,
    val label: String,
    val iconSize: Dp = 24.dp,
    // Lumi's tab draws the app's own robot rather than a stock glyph, so the tab and the bubble
    // outside the app are the same character.
    val robot: Boolean = false
)

private val MinPill = 62.dp      // the bar's own height at a normal font scale
private val MaxPill = 68.dp      // it is allowed to grow with large text, and no further
private val SideMargin = 16.dp
private val InnerPad = 20.dp     // keeps every tab clear of the bar's rounded ends
private val OutlineWidth = 1.5.dp
private val BottomGap = 10.dp    // clearance above the system gesture or navigation area
private val IconSize = 24.dp
private val IconLabelGap = 5.dp
private val LabelLine = 16.sp
private val TopPad = 8.dp
private val CapsuleHeight = 36.dp   // the active tab's capsule, behind its icon
private val CapsuleWidth = 52.dp
private val CapsuleTintLight = 0.18f
private val CapsuleTintDark = 0.26f  // the same tint reads dimmer on the night surface
private val ShadowRoom = 6.dp       // room under the pill for its shadow to show

/**
 * The floating bar.
 *
 * It sits off the screen edge rather than welded to it, clear of the system gesture area, with
 * rounded ends and a plain straight top edge.
 *
 * The tab she is on is marked by a capsule behind its icon, filled in a soft tint of the app's
 * colour with the icon in the full colour inside it. The inactive tabs stay grey with no capsule,
 * and there is no mark, dot or underline anywhere: the capsule is the only active cue.
 *
 * The capsule travels between tabs so a switch reads as movement rather than a jump, and it snaps
 * instead when the system's animations are turned off.
 */
@Composable
fun LumiFloatingBar(
    tabs: List<FloatingTab>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val colours = MaterialTheme.colorScheme
    // In Arabic the tabs run right to left, so the notch is mirrored with them.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val activeIndex = tabs.indexOfFirst { it.route == currentRoute }.let { if (it < 0) 0 else it }
    val motionAllowed = rememberMotionAllowed()
    val travel by animateFloatAsState(
        targetValue = activeIndex.toFloat(),
        animationSpec = if (motionAllowed) {
            tween(durationMillis = 200, easing = FastOutSlowInEasing)
        } else {
            snap()
        },
        label = "capsule-travel"
    )
    // The bar grows with large text instead of clipping the labels, up to a limit.
    val density = LocalDensity.current
    val labelHeight = with(density) { LabelLine.toDp() }
    val pill = (IconSize + IconLabelGap + labelHeight + TopPad + 9.dp).coerceIn(MinPill, MaxPill)
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SideMargin, end = SideMargin, bottom = systemBottom + BottomGap)
            .height(ShadowRoom + pill)
    ) {
        val pillTop = 0.dp
        val pillBottom = pill

        Canvas(modifier = Modifier.fillMaxSize()) {
            val innerLeft = InnerPad.toPx()
            val itemWidth = (size.width - innerLeft * 2) / tabs.size
            val travelX = innerLeft + (travel + 0.5f) * itemWidth
            val centreX = if (rtl) size.width - travelX else travelX
            val top = pillTop.toPx()
            val bottom = pillBottom.toPx()
            val radius = pill.toPx() / 2f
            val purple = colours.primary

            val pillPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        Rect(0f, top, size.width, bottom),
                        CornerRadius(radius, radius)
                    )
                )
            }
            listOf(6.dp.toPx() to 0.015f, 3.dp.toPx() to 0.022f, 1.5.dp.toPx() to 0.03f)
                .forEach { (dy, alpha) ->
                    translate(top = dy) { drawPath(pillPath, color = Color.Black.copy(alpha = alpha)) }
                }
            drawPath(pillPath, color = colours.surface)

            // The capsule behind the active icon, in a soft tint of the app's colour. It is drawn
            // on the pill, under the icons, and it is the only thing that moves.
            val capsuleTop = (TopPad - (CapsuleHeight - IconSize) / 2).coerceAtLeast(2.dp).toPx()
            val capsuleBottom = capsuleTop + CapsuleHeight.toPx()
            val capsuleHalf = CapsuleWidth.toPx() / 2f
            val capsule = Path().apply {
                addRoundRect(
                    RoundRect(
                        Rect(centreX - capsuleHalf, capsuleTop, centreX + capsuleHalf, capsuleBottom),
                        CornerRadius(CapsuleHeight.toPx() / 2f, CapsuleHeight.toPx() / 2f)
                    )
                )
            }
            // The same alpha reads much dimmer on the night surface, so it is lifted there to keep
            // the capsule as visible as it is in daylight.
            val tint = if (colours.surface.luminance() < 0.5f) CapsuleTintDark else CapsuleTintLight
            drawPath(capsule, color = purple.copy(alpha = tint))

            drawPath(pillPath, color = purple, style = Stroke(width = OutlineWidth.toPx()))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = InnerPad, end = InnerPad, top = 0.dp)
                .height(pill),
            verticalAlignment = Alignment.Top
        ) {
            tabs.forEachIndexed { index, tab ->
                val active = index == activeIndex
                // No animation on the state itself: it changes with the tap, and only the notch moves.
                // Two cues only: the notch over the tab, and its icon and word in Lumi's purple
                // against the grey of the others.
                val tint = if (active) colours.primary else colours.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(role = Role.Tab) { onSelect(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Spacer(Modifier.height(TopPad))
                    if (tab.robot) {
                        LumiRobot(
                            state = com.lumi.domain.model.LumiState.IDLE,
                            size = tab.iconSize,
                            still = true
                        )
                    } else {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.height(tab.iconSize)
                        )
                    }
                    Spacer(Modifier.height(IconLabelGap))
                    Text(
                        text = tab.label,
                        color = tint,
                        fontSize = 12.sp,
                        lineHeight = LabelLine,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** The bar over a blank page, for a render that shows the shape on its own. */
@Composable
fun FloatingBarPreview(tabs: List<FloatingTab>, activeRoute: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            LumiFloatingBar(tabs = tabs, currentRoute = activeRoute, onSelect = {})
        }
    }
}

/**
 * Whether the phone's animations are on. When they are off, the capsule jumps to the tab she
 * tapped instead of sliding, which is what a reduced-motion setting asks for.
 */
@Composable
private fun rememberMotionAllowed(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }
}
