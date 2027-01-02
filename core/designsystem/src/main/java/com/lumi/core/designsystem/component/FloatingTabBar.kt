package com.lumi.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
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
private val NotchRise = 6.dp     // the only lift the top edge takes over the active tab

/**
 * The floating bar.
 *
 * It sits off the screen edge rather than welded to it, clear of the system gesture area, with
 * rounded ends. The tab she is on is marked by the bar's own top edge bending over it: the outline
 * leaves the straight edge on a tangent, rises in a smooth bend and comes back down, and the page
 * shows through the bend rather than a filled shape sitting above the line.
 *
 * The notch, and only the notch, animates: the active icon and word change on the tap itself,
 * so there is never a moment where two tabs both look chosen.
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
    val travel by animateFloatAsState(
        targetValue = activeIndex.toFloat(),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "notch-travel"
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
            .height(NotchRise + pill)
    ) {
        val pillTop = NotchRise
        val pillBottom = NotchRise + pill

        Canvas(modifier = Modifier.fillMaxSize()) {
            val innerLeft = InnerPad.toPx()
            val itemWidth = (size.width - innerLeft * 2) / tabs.size
            val travelX = innerLeft + (travel + 0.5f) * itemWidth
            val centreX = if (rtl) size.width - travelX else travelX
            val top = pillTop.toPx()
            val bottom = pillBottom.toPx()
            val radius = pill.toPx() / 2f
            val purple = colours.primary
            // The notch is held inside the flat part of the top edge, so an end tab never has its
            // bend cut by the endcap. Its width is budgeted from the end tab's position, the tightest
            // one, so it is the same width under every tab instead of narrowing at the ends.
            val firstCentre = innerLeft + itemWidth / 2f
            // The widest the bend can be: its shoulder may sit right where the flat top edge
            // begins, with only the stroke's width kept clear of the endcap. The cell no longer
            // caps it, so the arc is as wide as the pill's ends allow.
            val half = minOf(
                itemWidth * 0.62f,
                firstCentre - radius - 2.dp.toPx()
            )
            val left = centreX - half
            val right = centreX + half
            val crownY = top - NotchRise.toPx()

            // One outline: the pill's edge, leaving into the bend on a tangent at both shoulders and
            // arriving at the crown on a tangent too, so there is no pinch at the base and no plateau.
            val shape = Path().apply {
                moveTo(radius, top)
                lineTo(left, top)
                cubicTo(
                    left + half * 0.58f, top,
                    centreX - half * 0.42f, crownY,
                    centreX, crownY
                )
                cubicTo(
                    centreX + half * 0.42f, crownY,
                    right - half * 0.58f, top,
                    right, top
                )
                lineTo(size.width - radius, top)
                arcTo(Rect(size.width - 2 * radius, top, size.width, bottom), 270f, 180f, false)
                lineTo(radius, bottom)
                arcTo(Rect(0f, top, 2 * radius, bottom), 90f, 180f, false)
                close()
            }
            // The pill is filled on its own, with a straight top edge: above that line is page, never
            // a filled bump. The shadow is drawn from this path, so it does not follow the bend.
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
            drawPath(shape, color = purple, style = Stroke(width = OutlineWidth.toPx()))

        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = InnerPad, end = InnerPad, top = NotchRise)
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
