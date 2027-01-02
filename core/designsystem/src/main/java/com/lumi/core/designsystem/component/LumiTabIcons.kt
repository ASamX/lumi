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
    "M4.4 8.4 A1.3 1.3 0 0 1 5.7 7.1 H14.3 A1.3 1.3 0 0 1 15.6 8.4 V17.2 A1.7 1.7 0 0 1 13.9 18.9 H6.1 A1.7 1.7 0 0 1 4.4 17.2 Z"
private const val MUG_HANDLE =
    "M15.6 10.5 H17.1 A2.3 2.3 0 0 1 19.4 12.8 V13.1 A2.3 2.3 0 0 1 17.1 15.4 H15.6"

/** A mug with a handle on the trailing side. */
val TabNourishOutline: ImageVector by lazy {
    glyph(
        "TabNourishOutline",
        listOf(Spec(MUG_BODY, stroked = true), Spec(MUG_HANDLE, stroked = true))
    )
}

/** The same mug filled, handle drawn as a heavy line. */
val TabNourishFilled: ImageVector by lazy {
    glyph(
        "TabNourishFilled",
        listOf(
            Spec(MUG_BODY, filled = true),
            Spec(MUG_HANDLE, stroked = true, width = 1.9f)
        )
    )
}

private const val SPROUT_STEM = "M12 20.2 V12.4"
private const val SPROUT_LEFT =
    "M12 12.4 C9.4 12.4 6.5 10.4 6.1 6.9 C9.8 6.9 11.8 9.2 12 12.4 Z"
private const val SPROUT_RIGHT =
    "M12 12.4 C14.6 12.4 17.5 10.4 17.9 6.9 C14.2 6.9 12.2 9.2 12 12.4 Z"

/** A sprout: a stem with a leaf on each side. */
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

private const val ROBOT_HEAD =
    "M5.6 8.4 A1.6 1.6 0 0 1 7.2 6.8 H16.8 A1.6 1.6 0 0 1 18.4 8.4 V16.4 A1.6 1.6 0 0 1 16.8 18 H7.2 A1.6 1.6 0 0 1 5.6 16.4 Z"
private const val ROBOT_AERIAL = "M12 6.8 V4.9"
private const val ROBOT_BULB = "M12 3.1 m-0.85 0 a0.85 0.85 0 1 0 1.7 0 a0.85 0.85 0 1 0 -1.7 0"
private const val ROBOT_EYES =
    "M9.6 11.7 m-1 0 a1 1 0 1 0 2 0 a1 1 0 1 0 -2 0 " +
        "M14.4 11.7 m-1 0 a1 1 0 1 0 2 0 a1 1 0 1 0 -2 0"
private const val ROBOT_MOUTH = "M10.2 14.7 H13.8"

/** A robot head with an aerial, two eyes and a mouth, the same character as the bubble. */
val TabLumiOutline: ImageVector by lazy {
    glyph(
        "TabLumiOutline",
        listOf(
            Spec(ROBOT_HEAD, stroked = true),
            Spec(ROBOT_AERIAL, stroked = true),
            Spec(ROBOT_BULB, filled = true),
            Spec(ROBOT_EYES, filled = true),
            Spec(ROBOT_MOUTH, stroked = true)
        )
    )
}

/** The same head filled, with the eyes left open. */
val TabLumiFilled: ImageVector by lazy {
    glyph(
        "TabLumiFilled",
        listOf(
            Spec(ROBOT_HEAD, filled = true),
            Spec(ROBOT_AERIAL, stroked = true, width = 1.8f),
            Spec(ROBOT_BULB, filled = true),
            Spec("$ROBOT_EYES $ROBOT_HEAD", filled = true, evenOdd = true),
            Spec(ROBOT_MOUTH, stroked = true, width = 1.7f)
        )
    )
}
