package com.lumi.core.designsystem.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumi.domain.model.LumiState
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lumi as she looks today: a small glossy lilac-and-white robot with a dark screen face,
 * curved smiling eyes and rosy cheeks.
 *
 * The drawing is driven by [LumiState] only, so a future 3D frame sequence can replace the
 * body of this composable without touching any screen. See LumiFrames.kt for that switch.
 */
@Composable
fun LumiRobot(
    state: LumiState,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp
) {
    val transition = rememberInfiniteTransition(label = "lumi")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationFor(state)),
            repeatMode = RepeatMode.Restart
        ),
        label = "t"
    )
    val wave by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave"
    )

    Box(modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.size(size)) {
            drawRobot(state = state, t = t, wave = wave)
        }
    }
}

private fun durationFor(state: LumiState): Int = when (state) {
    LumiState.IDLE -> 3400
    LumiState.GREETING -> 1400
    LumiState.THINKING -> 2200
    LumiState.COMFORTING -> 4200
}

private val HeadLight = Color(0xFFF4EEFB)
private val HeadLilac = Color(0xFFC9B4EC)
private val BodyWhite = Color(0xFFFBF8FE)
private val BodyLilac = Color(0xFFB79CE4)
private val VisorDark = Color(0xFF2C2635)
private val EyeGlow = Color(0xFFFFFFFF)
private val Cheek = Color(0xFFF2A9BC)
private val AntennaGlow = Color(0xFFFFC9D6)

private fun DrawScope.drawRobot(state: LumiState, t: Float, wave: Float) {
    val w = size.width
    val h = size.height
    val bob = sin(t * 2f * PI).toFloat() * h * 0.015f
    val breathe = 1f + sin(t * 2f * PI).toFloat() * 0.012f

    // ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.10f),
        topLeft = Offset(w * 0.26f, h * 0.90f),
        size = Size(w * 0.48f, h * 0.07f)
    )

    val bodyTop = h * 0.56f + bob
    val bodyW = w * 0.46f * breathe
    val bodyH = h * 0.32f * breathe

    // arms
    val armW = w * 0.10f
    val armH = h * 0.22f
    val waveAngle = if (state == LumiState.GREETING) -28f + wave * 26f else -6f
    rotate(degrees = waveAngle, pivot = Offset(w * 0.24f, bodyTop + h * 0.03f)) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(BodyWhite, HeadLilac), bodyTop, bodyTop + armH),
            topLeft = Offset(w * 0.20f, bodyTop + h * 0.02f),
            size = Size(armW, armH),
            cornerRadius = CornerRadius(armW / 2f)
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(BodyWhite, HeadLilac), bodyTop, bodyTop + armH),
        topLeft = Offset(w * 0.70f, bodyTop + h * 0.02f),
        size = Size(armW, armH),
        cornerRadius = CornerRadius(armW / 2f)
    )

    // body
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(BodyWhite, BodyLilac), bodyTop, bodyTop + bodyH),
        topLeft = Offset((w - bodyW) / 2f, bodyTop),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(w * 0.16f)
    )

    // chest panel
    val panelW = bodyW * 0.46f
    val panelH = bodyH * 0.36f
    drawRoundRect(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset((w - panelW) / 2f, bodyTop + bodyH * 0.30f),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(panelW * 0.35f)
    )
    val glow = if (state == LumiState.COMFORTING) 0.85f else 0.55f
    drawCircle(
        color = Cheek.copy(alpha = glow),
        radius = panelW * 0.16f,
        center = Offset(w / 2f, bodyTop + bodyH * 0.48f)
    )

    // head
    val headW = w * 0.56f
    val headH = h * 0.40f
    val headTop = h * 0.13f + bob
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(HeadLight, HeadLilac), headTop, headTop + headH),
        topLeft = Offset((w - headW) / 2f, headTop),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(headW * 0.30f)
    )

    // ears
    drawCircle(color = HeadLilac, radius = w * 0.035f, center = Offset(w * 0.20f, headTop + headH * 0.45f))
    drawCircle(color = HeadLilac, radius = w * 0.035f, center = Offset(w * 0.80f, headTop + headH * 0.45f))

    // antenna
    val antennaPulse = 0.5f + 0.5f * sin(t * 2f * PI).toFloat()
    drawLine(
        color = HeadLilac,
        start = Offset(w / 2f, headTop),
        end = Offset(w / 2f, headTop - h * 0.07f),
        strokeWidth = w * 0.012f
    )
    drawCircle(
        color = AntennaGlow.copy(alpha = 0.45f + 0.4f * antennaPulse),
        radius = w * 0.032f,
        center = Offset(w / 2f, headTop - h * 0.075f)
    )

    // visor
    val visorW = headW * 0.76f
    val visorH = headH * 0.60f
    val visorTop = headTop + headH * 0.18f
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(VisorDark, Color(0xFF3B3348)),
            visorTop,
            visorTop + visorH
        ),
        topLeft = Offset((w - visorW) / 2f, visorTop),
        size = Size(visorW, visorH),
        cornerRadius = CornerRadius(visorW * 0.28f)
    )
    // gloss
    drawRoundRect(
        color = Color.White.copy(alpha = 0.10f),
        topLeft = Offset((w - visorW) / 2f + visorW * 0.10f, visorTop + visorH * 0.08f),
        size = Size(visorW * 0.80f, visorH * 0.30f),
        cornerRadius = CornerRadius(visorW * 0.20f)
    )

    // eyes
    val eyeY = visorTop + visorH * 0.46f
    val eyeGap = visorW * 0.22f
    val blink = when (state) {
        LumiState.COMFORTING -> 0.55f
        else -> if (t < 0.06f) 0.15f else 1f
    }
    when (state) {
        LumiState.THINKING -> {
            drawCircle(EyeGlow, radius = visorW * 0.055f, center = Offset(w / 2f - eyeGap, eyeY - visorH * 0.06f))
            drawCircle(EyeGlow, radius = visorW * 0.055f, center = Offset(w / 2f + eyeGap, eyeY - visorH * 0.06f))
        }
        else -> {
            drawHappyEye(center = Offset(w / 2f - eyeGap, eyeY), width = visorW * 0.16f, blink = blink)
            drawHappyEye(center = Offset(w / 2f + eyeGap, eyeY), width = visorW * 0.16f, blink = blink)
        }
    }

    // cheeks
    drawCircle(
        color = Cheek.copy(alpha = if (state == LumiState.COMFORTING) 0.75f else 0.45f),
        radius = visorW * 0.055f,
        center = Offset(w / 2f - visorW * 0.30f, visorTop + visorH * 0.78f)
    )
    drawCircle(
        color = Cheek.copy(alpha = if (state == LumiState.COMFORTING) 0.75f else 0.45f),
        radius = visorW * 0.055f,
        center = Offset(w / 2f + visorW * 0.30f, visorTop + visorH * 0.78f)
    )
}

private fun DrawScope.drawHappyEye(center: Offset, width: Float, blink: Float) {
    val path = Path().apply {
        moveTo(center.x - width / 2f, center.y)
        quadraticTo(center.x, center.y - width * 0.55f * blink, center.x + width / 2f, center.y)
    }
    drawPath(path = path, color = EyeGlow, style = Stroke(width = width * 0.16f))
}
