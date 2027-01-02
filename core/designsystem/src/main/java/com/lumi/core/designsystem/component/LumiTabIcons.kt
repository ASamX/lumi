package com.lumi.core.designsystem.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The five tab glyphs, drawn here rather than taken from the stock icon set.
 *
 * The reference bar has thin line icons, and a Material glyph cannot be thinned at draw time: its
 * stroke is baked into the vector. These are the same five shapes drawn as paths on a 24 unit
 * grid with a 1.6 unit stroke, each with a filled twin for the tab she is on. They carry no
 * dependency, they tint through Icon like any other vector, and the filled twin is the same
 * outline with the middle closed in.
 *
 * Every glyph is drawn to read the same in both directions: the bar does not mirror its icons,
 * so none of them carries a direction in its shape.
 */
private data class Spec(
    val d: String,
    val filled: Boolean = false,
    val stroked: Boolean = false,
    val width: Float = 1.6f,
    val evenOdd: Boolean = false
)

private fun glyph(name: String, specs: List<Spec>): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )
    specs.forEach { spec ->
        builder.addPath(
            pathData = addPathNodes(spec.d),
            pathFillType = if (spec.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = if (spec.filled) SolidColor(Color.Black) else null,
            stroke = if (spec.stroked) SolidColor(Color.Black) else null,
            strokeLineWidth = spec.width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }
    return builder.build()
}

private const val HOUSE_BODY =
    "M4.2 10.6 L12 4.2 L19.8 10.6 V19.2 A0.9 0.9 0 0 1 18.9 20.1 H5.1 A0.9 0.9 0 0 1 4.2 19.2 Z"
private const val HOUSE_DOOR = "M9.9 20.1 V14.4 H14.1 V20.1"

/** A house: roof and walls as one line, a door under it. */
val TabHomeOutline: ImageVector by lazy {
    glyph(
        "TabHomeOutline",
        listOf(Spec(HOUSE_BODY, stroked = true), Spec(HOUSE_DOOR, stroked = true))
    )
}

/** The same house closed in, with the doorway left open. */
val TabHomeFilled: ImageVector by lazy {
    glyph("TabHomeFilled", listOf(Spec("$HOUSE_BODY $HOUSE_DOOR", filled = true, evenOdd = true)))
}

private const val CAL_BODY =
    "M4.4 7.6 A1.6 1.6 0 0 1 6 6 H18 A1.6 1.6 0 0 1 19.6 7.6 V18.4 A1.6 1.6 0 0 1 18 20 H6 A1.6 1.6 0 0 1 4.4 18.4 Z"
private const val CAL_HANGERS = "M8.6 4.1 V7.6 M15.4 4.1 V7.6"
private const val CAL_HEADER = "M4.4 10.4 H19.6"
private const val CAL_DOTS =
    "M8.6 13.7 m-0.95 0 a0.95 0.95 0 1 0 1.9 0 a0.95 0.95 0 1 0 -1.9 0 " +
        "M12 13.7 m-0.95 0 a0.95 0.95 0 1 0 1.9 0 a0.95 0.95 0 1 0 -1.9 0 " +
        "M15.4 13.7 m-0.95 0 a0.95 0.95 0 1 0 1.9 0 a0.95 0.95 0 1 0 -1.9 0 " +
        "M8.6 17 m-0.95 0 a0.95 0.95 0 1 0 1.9 0 a0.95 0.95 0 1 0 -1.9 0 " +
        "M12 17 m-0.95 0 a0.95 0.95 0 1 0 1.9 0 a0.95 0.95 0 1 0 -1.9 0"

/** A calendar with its two hangers, a header line and the day dots. */
val TabCycleOutline: ImageVector by lazy {
    glyph(
        "TabCycleOutline",
        listOf(
            Spec(CAL_BODY, stroked = true),
            Spec(CAL_HANGERS, stroked = true),
            Spec(CAL_HEADER, stroked = true),
            Spec(CAL_DOTS, filled = true)
        )
    )
}

/** The same calendar with the body closed in and the day dots left open. */
val TabCycleFilled: ImageVector by lazy {
    glyph(
        "TabCycleFilled",
        listOf(
            Spec(CAL_BODY, filled = true),
            Spec(CAL_HANGERS, stroked = true, width = 1.8f),
            Spec("$CAL_DOTS $CAL_BODY", filled = true, evenOdd = true)
        )
    )
}

private const val MUG_BODY =
    "M5 7.4 H14.6 L13.6 17.5 A1.7 1.7 0 0 1 11.9 19 H7.7 A1.7 1.7 0 0 1 6 17.5 Z"
private const val MUG_RIM = "M5.4 9.5 H14.2"
private const val MUG_HANDLE =
    "M14.6 9.7 H16.1 A2.3 2.3 0 0 1 18.4 12 V12.6 A2.3 2.3 0 0 1 16.1 14.9 H14.2"

/** A cup: an open top with a rim line, sides that taper to the base, and a handle loop. */
val TabNourishOutline: ImageVector by lazy {
    glyph(
        "TabNourishOutline",
        listOf(
            Spec(MUG_BODY, stroked = true),
            Spec(MUG_RIM, stroked = true, width = 1.3f),
            Spec(MUG_HANDLE, stroked = true)
        )
    )
}

/** The same cup filled, with the rim left open and the handle drawn as a heavy loop. */
val TabNourishFilled: ImageVector by lazy {
    glyph(
        "TabNourishFilled",
        listOf(
            Spec(MUG_BODY, filled = true),
            Spec("M6.5 9.3 H13.1 V10.6 H6.5 Z", filled = true, evenOdd = true),
            Spec(MUG_HANDLE, stroked = true, width = 2f)
        )
    )
}

private const val SPROUT_STEM = "M12 20.2 V11.7"
private const val SPROUT_LEFT =
    "M12 11.7 C12 8.4 9.5 5.9 5.7 5.4 C5.5 9.6 8.2 11.7 12 11.7 Z"
private const val SPROUT_RIGHT =
    "M12 11.7 C12 8.4 14.5 5.9 18.3 5.4 C18.5 9.6 15.8 11.7 12 11.7 Z"

/** A sprout: a stem with one broad leaf on each side, meeting it at the same point. */
val TabCareOutline: ImageVector by lazy {
    glyph(
        "TabCareOutline",
        listOf(
            Spec(SPROUT_STEM, stroked = true),
            Spec(SPROUT_LEFT, stroked = true),
            Spec(SPROUT_RIGHT, stroked = true)
        )
    )
}

/** The same sprout with both leaves filled. */
val TabCareFilled: ImageVector by lazy {
    glyph(
        "TabCareFilled",
        listOf(
            Spec(SPROUT_STEM, stroked = true, width = 1.9f),
            Spec(SPROUT_LEFT, filled = true),
            Spec(SPROUT_RIGHT, filled = true)
        )
    )
}
