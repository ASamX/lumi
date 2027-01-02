package com.lumi.core.designsystem.component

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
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
    // The active tab shows the filled silhouette of the same glyph, the inactive ones the outline,
    // so the tab she is on reads as solid without a second colour having to carry it alone.
    val activeIcon: ImageVector = icon,
    val iconSize: Dp = 24.dp,
    // Lumi's tab draws the app's own robot rather than a stock glyph, so the tab and the bubble
    // outside the app are the same character.
    val robot: Boolean = false
)

private val MinPill = 68.dp      // the bar's own height at a normal font scale
private val MaxPill = 80.dp      // it is allowed to grow with large text, and no further
private val SideMargin = 16.dp
private val InnerPad = 20.dp     // keeps every tab clear of the bar's rounded ends
private val BarPad = 6.dp        // between the bar's edge and the capsule
private val CapsuleVpad = 6.dp   // inside the capsule, above the icon and under the word
private val OutlineWidth = 1.dp      // a hairline, the weight of a card divider
private val BottomGap = 2.dp     // plus the glow room, this keeps it clear of the gesture area
private val IconSize = 24.dp
private val IconLabelGap = 4.dp
private val LabelLine = 16.sp
private val GlowRoom = 26.dp     // room under the bar for its shadow and the soft glow to show
private val CapsuleTintLight = 0.18f
private val CapsuleTintDark = 0.26f  // the same tint reads dimmer on the night surface
private val GlowTintLight = 0.24f
private val GlowTintDark = 0.30f
private val CapsuleCorner = 20.dp

/**
 * The floating bar.
 *
 * It sits off the screen edge rather than welded to it, clear of the system gesture area, with
 * rounded ends, a plain straight top edge and a hairline outline that is barely there.
 *
 * The tab she is on is marked by a capsule that wraps its icon and its word together, filled in a
 * soft tint of the app's colour, with both the icon and the word in the full colour inside it. The
 * inactive tabs stay grey with no capsule, and there is no mark, dot or underline anywhere: the
 * capsule is the only active cue.
 *
 * The capsule travels between tabs so a switch reads as movement rather than a jump, and it snaps
 * instead when the system's animations are turned off.
 *
 * A soft purple glow bleeds from under the bottom-left of the bar, low enough to read as light on
 * the page rather than a spotlight on the bar.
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
    // In Arabic the tabs run right to left, so the capsule is mirrored with them.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val activeIndex = tabs.indexOfFirst { it.route == currentRoute }.let { if (it < 0) 0 else it }
    val motionAllowed = rememberMotionAllowed()
    val travel by androidx.compose.animation.core.animateFloatAsState(
        targetValue = activeIndex.toFloat(),
        animationSpec = if (motionAllowed) {
            androidx.compose.animation.core.tween(
                durationMillis = 240,
                easing = androidx.compose.animation.core.LinearOutSlowInEasing
            )
        } else {
            androidx.compose.animation.core.snap()
        },
        label = "capsule-travel"
    )
    // The bar grows with large text instead of clipping the labels, up to a limit.
    val density = LocalDensity.current
    val labelHeight = with(density) { LabelLine.toDp() }
    val pill = (IconSize + IconLabelGap + labelHeight + CapsuleVpad * 2 + BarPad * 2)
        .coerceIn(MinPill, MaxPill)
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SideMargin, end = SideMargin, bottom = systemBottom + BottomGap)
            .height(GlowRoom + pill)
    ) {
        val nightSurface = colours.surface.luminance() < 0.5f
        val glowTint = if (nightSurface) GlowTintDark else GlowTintLight

        Canvas(modifier = Modifier.fillMaxSize()) {
            val innerLeft = InnerPad.toPx()
            val itemWidth = (size.width - innerLeft * 2) / tabs.size
            val travelX = innerLeft + (travel + 0.5f) * itemWidth
            val centreX = if (rtl) size.width - travelX else travelX
            val top = 0f
            val bottom = pill.toPx()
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
            // The glow first, so the bar itself covers its middle and only the spill shows: it
            // sits low and to the left, under the bar's bottom-left corner.
            val glowCentre = Offset(size.width * 0.14f, size.height * 0.88f)
            val glowRadius = minOf(size.width, size.height) * 0.65f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        purple.copy(alpha = glowTint),
                        purple.copy(alpha = glowTint * 0.55f),
                        purple.copy(alpha = glowTint * 0.18f),
                        Color.Transparent
                    ),
                    stops = listOf(0f, 0.35f, 0.68f, 1f),
                    center = glowCentre,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = glowCentre
            )
            listOf(6.dp.toPx() to 0.015f, 3.dp.toPx() to 0.022f, 1.5.dp.toPx() to 0.03f)
                .forEach { (dy, alpha) ->
                    translate(top = dy) { drawPath(pillPath, color = Color.Black.copy(alpha = alpha)) }
                }
            drawPath(pillPath, color = colours.surface)

            // The capsule wraps the icon and the word together, and it is the only thing that
            // moves. Its width follows the cell so the word stays inside it on a narrow phone.
            val capsuleTop = BarPad.toPx()
            val capsuleBottom = bottom - BarPad.toPx()
            val capsuleHalf = (itemWidth - 6.dp.toPx()).coerceAtMost(76.dp.toPx())
                .coerceAtLeast(40.dp.toPx()) / 2f
            val capsule = Path().apply {
                addRoundRect(
                    RoundRect(
                        Rect(centreX - capsuleHalf, capsuleTop, centreX + capsuleHalf, capsuleBottom),
                        CornerRadius(CapsuleCorner.toPx(), CapsuleCorner.toPx())
                    )
                )
            }
            // The same alpha reads much dimmer on the night surface, so it is lifted there to keep
            // the capsule as visible as it is in daylight.
            val tint = if (nightSurface) CapsuleTintDark else CapsuleTintLight
            drawPath(capsule, color = purple.copy(alpha = tint))

            drawPath(
                pillPath,
                color = colours.outlineVariant.copy(alpha = 0.38f),
                style = Stroke(width = OutlineWidth.toPx())
            )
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
                // Two cues only: the capsule over the tab, and its icon and word in Lumi's purple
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
                    Spacer(Modifier.height(BarPad + CapsuleVpad))
                    if (tab.robot) {
                        LumiRobot(
                            state = com.lumi.domain.model.LumiState.IDLE,
                            size = tab.iconSize,
                            still = true
                        )
                    } else {
                        Icon(
                            imageVector = if (active) tab.activeIcon else tab.icon,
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
