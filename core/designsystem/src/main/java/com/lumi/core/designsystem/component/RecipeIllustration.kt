package com.lumi.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.lumi.domain.model.RecipeCategory

/**
 * A quiet drawing for a recipe, by category.
 *
 * It is the category, never the dish: a cup for a drink, a bowl for breakfast, a plate for a
 * main. That way it cannot suggest that this particular recipe looks like the picture, which is
 * exactly what a stock photograph would do. Flat shapes, the app's own colours, drawn here, so
 * there is no asset to ship and nothing to download.
 */
@Composable
fun RecipeIllustration(
    category: RecipeCategory,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 140.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            drawCategory(category)
        }
    }
}

private val Cream = Color(0xFFFBF3EA)
private val Soft = Color(0xFFF1E6D8)
private val Ink = Color(0xFF6E5C7A)
private val Warm = Color(0xFFE8B48A)
private val SoftGreen = Color(0xFF9DC7A8)

private fun DrawScope.drawCategory(category: RecipeCategory) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.54f
    val r = minOf(w, h) * 0.30f

    // A soft plate-shadow under every drawing, so the set reads as one family.
    drawOval(
        color = Ink.copy(alpha = 0.06f),
        topLeft = Offset(cx - r * 1.25f, cy + r * 0.72f),
        size = Size(r * 2.5f, r * 0.34f)
    )

    when (category) {
        RecipeCategory.DRINK -> {
            // A cup with a handle and two quiet steam lines.
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Cream, Soft), cy - r * 0.55f, cy + r * 0.75f),
                topLeft = Offset(cx - r * 0.62f, cy - r * 0.55f),
                size = Size(r * 1.24f, r * 1.30f),
                cornerRadius = CornerRadius(r * 0.26f)
            )
            drawRoundRect(
                color = Ink.copy(alpha = 0.22f),
                topLeft = Offset(cx - r * 0.62f, cy - r * 0.55f),
                size = Size(r * 1.24f, r * 1.30f),
                cornerRadius = CornerRadius(r * 0.26f),
                style = Stroke(width = r * 0.06f)
            )
            drawRoundRect(
                color = Soft,
                topLeft = Offset(cx - r * 0.62f, cy - r * 0.55f),
                size = Size(r * 1.24f, r * 0.30f),
                cornerRadius = CornerRadius(r * 0.15f)
            )
            drawCircle(
                color = Soft,
                radius = r * 0.34f,
                center = Offset(cx + r * 0.72f, cy + r * 0.10f),
                style = Stroke(width = r * 0.14f)
            )
            listOf(-0.28f, 0.10f).forEach { dx ->
                val path = Path().apply {
                    moveTo(cx + r * dx, cy - r * 0.75f)
                    quadraticTo(cx + r * (dx + 0.16f), cy - r * 1.02f, cx + r * dx, cy - r * 1.28f)
                }
                drawPath(path, color = Warm.copy(alpha = 0.55f), style = Stroke(width = r * 0.07f))
            }
        }
        RecipeCategory.BREAKFAST -> {
            // A bowl, filled, with a spoon laid beside it.
            drawArc(
                color = Soft,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - r, cy - r * 0.15f),
                size = Size(r * 2f, r * 1.5f)
            )
            drawArc(
                color = Ink.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r * 0.15f),
                size = Size(r * 2f, r * 1.5f),
                style = Stroke(width = r * 0.06f)
            )
            drawOval(
                color = Cream,
                topLeft = Offset(cx - r, cy - r * 0.30f),
                size = Size(r * 2f, r * 0.42f)
            )
            drawOval(
                color = Ink.copy(alpha = 0.22f),
                topLeft = Offset(cx - r, cy - r * 0.30f),
                size = Size(r * 2f, r * 0.42f),
                style = Stroke(width = r * 0.05f)
            )
            drawCircle(color = SoftGreen, radius = r * 0.13f, center = Offset(cx - r * 0.28f, cy - r * 0.12f))
            drawCircle(color = Warm, radius = r * 0.11f, center = Offset(cx + r * 0.22f, cy - r * 0.14f))
            drawRoundRect(
                color = Soft,
                topLeft = Offset(cx + r * 1.05f, cy - r * 0.45f),
                size = Size(r * 0.16f, r * 1.0f),
                cornerRadius = CornerRadius(r * 0.08f)
            )
            drawCircle(color = Soft, radius = r * 0.14f, center = Offset(cx + r * 1.13f, cy - r * 0.48f))
        }
        RecipeCategory.SNACK -> {
            // A small plate with three pieces on it.
            drawOval(color = Cream, topLeft = Offset(cx - r, cy - r * 0.1f), size = Size(r * 2f, r * 0.62f))
            drawOval(
                color = Soft,
                topLeft = Offset(cx - r, cy - r * 0.1f),
                size = Size(r * 2f, r * 0.62f),
                style = Stroke(width = r * 0.06f)
            )
            listOf(-0.42f, 0f, 0.42f).forEach { dx ->
                drawCircle(color = Warm, radius = r * 0.17f, center = Offset(cx + r * dx, cy - r * 0.06f))
            }
        }
        RecipeCategory.DESSERT -> {
            // A small dome on a plate, with one candle-free dot on top: no occasion implied.
            drawOval(color = Cream, topLeft = Offset(cx - r, cy + r * 0.30f), size = Size(r * 2f, r * 0.42f))
            val dome = Path().apply {
                moveTo(cx - r * 0.72f, cy + r * 0.34f)
                quadraticTo(cx, cy - r * 0.95f, cx + r * 0.72f, cy + r * 0.34f)
                close()
            }
            drawPath(dome, color = Soft)
            drawPath(dome, color = Ink.copy(alpha = 0.22f), style = Stroke(width = r * 0.06f))
            drawCircle(color = Warm, radius = r * 0.10f, center = Offset(cx, cy - r * 0.42f))
        }
        RecipeCategory.MAIN -> {
            // A plate with a rounded mound and two greens beside it.
            drawOval(color = Cream, topLeft = Offset(cx - r, cy - r * 0.05f), size = Size(r * 2f, r * 1.05f))
            drawOval(
                color = Soft,
                topLeft = Offset(cx - r, cy - r * 0.05f),
                size = Size(r * 2f, r * 1.05f),
                style = Stroke(width = r * 0.06f)
            )
            drawOval(color = Warm, topLeft = Offset(cx - r * 0.45f, cy + r * 0.10f), size = Size(r * 0.9f, r * 0.46f))
            drawCircle(color = SoftGreen, radius = r * 0.14f, center = Offset(cx + r * 0.50f, cy + r * 0.28f))
            drawCircle(color = SoftGreen, radius = r * 0.10f, center = Offset(cx + r * 0.68f, cy + r * 0.42f))
        }
    }
}
