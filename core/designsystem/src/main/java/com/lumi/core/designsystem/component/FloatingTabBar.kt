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
    // Null on the Lumi tab, which draws the app's own robot character instead of a glyph.
    val icon: ImageVector? = null,
    val label: String,
    // The active tab shows the filled silhouette of the same glyph, the inactive ones the outline,
    // so the tab she is on reads as solid without a second colour having to carry it alone.
    val activeIcon: ImageVector? = icon,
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
private val CapsuleCorner = 20.dp

// The night palette is the one taken from the reference image, so it is exact rather than themed.
private val NightBarFill = Color(0xFF211A2D)
private val NightOutline = Color(0xFF6B588A)
private val NightViolet = Color(0xFFC4B5FD)
private val NightInactive = Color(0xFFD0C9DE)
private const val NightOutlineAlpha = 0.38f
private const val NightCapsuleAlpha = 0.26f
private const val NightInactiveAlpha = 0.75f
private const val NightGlowAlpha = 0.12f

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

    // Two palettes: the reference's exact night values, and the app's own colours in daylight,
    // where a dark fill and a pale violet would fight the page.
    val night = colours.surface.luminance() < 0.5f
    val barFill = if (night) NightBarFill else colours.surface
    val outlineColor = if (night) NightOutline.copy(alpha = NightOutlineAlpha) else colours.outlineVariant.copy(alpha = 0.38f)
    val capsuleColor = if (night) NightViolet.copy(alpha = NightCapsuleAlpha) else colours.primary.copy(alpha = CapsuleTintLight)
    val activeTint = if (night) NightViolet else colours.primary
    val inactiveTint = if (night) NightInactive.copy(alpha = NightInactiveAlpha) else colours.onSurfaceVariant

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SideMargin, end = SideMargin, bottom = systemBottom + BottomGap)
            .height(GlowRoom + pill)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val innerLeft = InnerPad.toPx()
            val itemWidth = (size.width - innerLeft * 2) / tabs.size
            val travelX = innerLeft + (travel + 0.5f) * itemWidth
            val centreX = if (rtl) size.width - travelX else travelX
            val top = 0f
            val bottom = pill.toPx()
            val radius = pill.toPx() / 2f

            val pillPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        Rect(0f, top, size.width, bottom),
                        CornerRadius(radius, radius)
                    )
                )
            }
            // The glow is a night-only cue: a purple haze on a cream page reads as a smudge, so
            // in daylight there is none at all. It sits low and to the left, behind the bar, so
            // only the spill shows.
            if (night) {
                // Anchored on the box's own bottom-left corner, which is below the bar rather than
                // under any tab: a glow that sat under a column read as that tab being lit. The
                // centre sits exactly on the corner so the canvas clip cuts it along the gradient's
                // own axis, which leaves no straight seam where it is cut.
                val glowCentre = Offset(0f, size.height)
                val glowRadius = minOf(size.width, size.height) * 0.62f
                drawCircle(
                    // Colour stops as pairs: this Compose version's radialGradient takes either
                    // colours or stops, not both, and the falloff needs the stops.
                    brush = Brush.radialGradient(
                        0f to NightViolet.copy(alpha = NightGlowAlpha),
                        0.35f to NightViolet.copy(alpha = NightGlowAlpha * 0.55f),
                        0.68f to NightViolet.copy(alpha = NightGlowAlpha * 0.18f),
                        1f to Color.Transparent,
                        center = glowCentre,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = glowCentre
                )
            }
            listOf(6.dp.toPx() to 0.015f, 3.dp.toPx() to 0.022f, 1.5.dp.toPx() to 0.03f)
                .forEach { (dy, alpha) ->
                    translate(top = dy) { drawPath(pillPath, color = Color.Black.copy(alpha = alpha)) }
                }
            drawPath(pillPath, color = barFill)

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
            drawPath(capsule, color = capsuleColor)

            drawPath(
                pillPath,
                color = outlineColor,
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
                val tint = if (active) activeTint else inactiveTint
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
                        val glyph = if (active) tab.activeIcon else tab.icon
                        if (glyph != null) {
                            Icon(
                                imageVector = glyph,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.height(tab.iconSize)
                            )
                        }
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
