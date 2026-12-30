package com.lumi.core.designsystem.component

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.lumi.domain.model.LumiState
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lumi as she looks today: a small glossy lilac-and-white robot with a dark screen face,
 * curved smiling eyes and rosy cheeks.
 *
 * Only the four sprint states exist: idle, greeting, thinking and comforting. The drawing
 * pauses whenever the screen is not resumed, falls back to a still picture when the system
 * animation scale is off, and crossfades in 250 ms between states.
 *
 * A future 3D frame sequence replaces the body of this composable; no screen changes.
 */
@Composable
fun LumiRobot(
    state: LumiState,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animationsEnabled = rememberAnimationsEnabled()
    val moving = lifecycleState.isAtLeast(Lifecycle.State.RESUMED) && animationsEnabled

    AnimatedContent(
        targetState = state,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
        label = "lumiState"
    ) { target ->
        Box(modifier = modifier.size(size)) {
            if (moving) {
                val transition = rememberInfiniteTransition(label = "lumi")
                val t by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = durationFor(target), easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "t"
                )
                Canvas(modifier = Modifier.size(size)) {
                    drawRobot(state = target, t = t)
                }
            } else {
                Canvas(modifier = Modifier.size(size)) {
                    drawRobot(state = target, t = 0.28f, still = true)
                }
            }
        }
    }
}

@Composable
private fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f) != 0f
    }
}

/** §5C timings. */
private fun durationFor(state: LumiState): Int = when (state) {
    LumiState.IDLE -> 3500
    LumiState.GREETING -> 900
    LumiState.THINKING -> 1500
    LumiState.COMFORTING -> 750
}

private val HeadLight = Color(0xFFF4EEFB)
private val HeadLilac = Color(0xFFC9B4EC)
private val BodyWhite = Color(0xFFFBF8FE)
private val BodyLilac = Color(0xFFA98BEF)
private val VisorDark = Color(0xFF2C2635)
private val EyeGlow = Color(0xFFFFFFFF)
private val Cheek = Color(0xFFF2A9BC)
private val AntennaGlow = Color(0xFFFFC9D6)

private fun DrawScope.drawRobot(state: LumiState, t: Float, still: Boolean = false) {
    val w = size.width
    val h = size.height
    val phase = sin(t * 2f * PI).toFloat()
    val bob = if (still) 0f else phase * h * 0.015f

    drawOval(
        color = Color.Black.copy(alpha = 0.10f),
        topLeft = Offset(w * 0.26f, h * 0.90f),
        size = Size(w * 0.48f, h * 0.07f)
    )

    val tilt = when (state) {
        LumiState.THINKING -> -13f
        else -> 0f
    }

    rotate(degrees = tilt, pivot = Offset(w / 2f, h * 0.62f)) {
        val bodyTop = h * 0.56f + bob
        val bodyW = w * 0.46f
        val bodyH = h * 0.32f

        val armW = w * 0.10f
        val armH = h * 0.22f
        val waveAngle = when (state) {
            LumiState.GREETING -> -30f + phase * 28f
            LumiState.THINKING -> -18f
            else -> -6f
        }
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

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(BodyWhite, BodyLilac), bodyTop, bodyTop + bodyH),
            topLeft = Offset((w - bodyW) / 2f, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(w * 0.15f)
        )

        val panelW = bodyW * 0.46f
        val panelH = bodyH * 0.36f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset((w - panelW) / 2f, bodyTop + bodyH * 0.30f),
            size = Size(panelW, panelH),
            cornerRadius = CornerRadius(panelW * 0.35f)
        )

        if (state == LumiState.COMFORTING) {
            drawHeart(
                center = Offset(w / 2f, bodyTop + bodyH * 0.50f),
                width = panelW * 0.46f,
                color = Cheek
            )
        } else {
            drawCircle(
                color = Cheek.copy(alpha = 0.55f),
                radius = panelW * 0.16f,
                center = Offset(w / 2f, bodyTop + bodyH * 0.48f)
            )
        }

        val headW = w * 0.56f
        val headH = h * 0.40f
        val headTop = h * 0.13f + bob
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(HeadLight, HeadLilac), headTop, headTop + headH),
            topLeft = Offset((w - headW) / 2f, headTop),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(headW * 0.28f)
        )

        drawCircle(color = HeadLilac, radius = w * 0.035f, center = Offset(w * 0.20f, headTop + headH * 0.45f))
        drawCircle(color = HeadLilac, radius = w * 0.035f, center = Offset(w * 0.80f, headTop + headH * 0.45f))

        val antennaPulse = 0.5f + 0.5f * phase
        drawLine(
            color = HeadLilac,
            start = Offset(w / 2f, headTop),
            end = Offset(w / 2f, headTop - h * 0.07f),
            strokeWidth = w * 0.012f
        )
        drawCircle(
            color = AntennaGlow.copy(alpha = if (still) 0.7f else 0.45f + 0.4f * antennaPulse),
            radius = w * 0.032f,
            center = Offset(w / 2f, headTop - h * 0.075f)
        )

        val visorW = headW * 0.76f
        val visorH = headH * 0.60f
        val visorTop = headTop + headH * 0.18f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(VisorDark, Color(0xFF3B3348)), visorTop, visorTop + visorH),
            topLeft = Offset((w - visorW) / 2f, visorTop),
            size = Size(visorW, visorH),
            cornerRadius = CornerRadius(visorW * 0.26f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.10f),
            topLeft = Offset((w - visorW) / 2f + visorW * 0.10f, visorTop + visorH * 0.08f),
            size = Size(visorW * 0.80f, visorH * 0.30f),
            cornerRadius = CornerRadius(visorW * 0.20f)
        )

        val eyeY = visorTop + visorH * 0.46f
        val eyeGap = visorW * 0.22f
        val cycleMs = durationFor(state).toFloat()
        val blinkWindow = if (still) false else (t * cycleMs) < 180f && state != LumiState.THINKING

        when (state) {
            LumiState.THINKING -> {
                drawCircle(EyeGlow, radius = visorW * 0.05f, center = Offset(w / 2f - eyeGap, eyeY - visorH * 0.08f))
                drawCircle(EyeGlow, radius = visorW * 0.05f, center = Offset(w / 2f + eyeGap, eyeY - visorH * 0.08f))
            }
            LumiState.COMFORTING -> {
                drawHappyEye(Offset(w / 2f - eyeGap, eyeY), visorW * 0.15f, 0.7f)
                drawHappyEye(Offset(w / 2f + eyeGap, eyeY), visorW * 0.15f, 0.7f)
            }
            LumiState.GREETING -> {
                // A closed, smiling face: the eyes curve up with the mouth.
                drawHappyEye(Offset(w / 2f - eyeGap, eyeY), visorW * 0.15f, 0.85f)
                drawHappyEye(Offset(w / 2f + eyeGap, eyeY), visorW * 0.15f, 0.85f)
            }
            else -> {
                val openness = if (blinkWindow) 0.12f else 1f
                drawHappyEye(Offset(w / 2f - eyeGap, eyeY), visorW * 0.16f, openness)
                drawHappyEye(Offset(w / 2f + eyeGap, eyeY), visorW * 0.16f, openness)
            }
        }

        // Mouth: a real smile, widest when greeting, small and flat when thinking.
        val mouthCenter = Offset(w / 2f, visorTop + visorH * 0.72f)
        val smileHalf = when (state) {
            LumiState.GREETING -> visorW * 0.10f
            LumiState.THINKING -> visorW * 0.07f
            LumiState.COMFORTING -> visorW * 0.09f
            else -> visorW * 0.09f
        }
        val smileDepth = when (state) {
            LumiState.GREETING -> 0.55f
            LumiState.THINKING -> 0.10f
            else -> 0.40f
        }
        val mouth = Path().apply {
            moveTo(mouthCenter.x - smileHalf, mouthCenter.y)
            quadraticBezierTo(
                mouthCenter.x,
                mouthCenter.y + smileHalf * smileDepth * 2f,
                mouthCenter.x + smileHalf,
                mouthCenter.y
            )
        }
        drawPath(
            path = mouth,
            color = EyeGlow,
            style = Stroke(width = visorW * 0.042f, cap = StrokeCap.Round)
        )

        val cheekAlpha = if (state == LumiState.COMFORTING) 0.7f else 0.45f
        drawCircle(Cheek.copy(alpha = cheekAlpha), visorW * 0.055f, Offset(w / 2f - visorW * 0.30f, visorTop + visorH * 0.78f))
        drawCircle(Cheek.copy(alpha = cheekAlpha), visorW * 0.055f, Offset(w / 2f + visorW * 0.30f, visorTop + visorH * 0.78f))
    }
}

private fun DrawScope.drawHeart(center: Offset, width: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y + width * 0.42f)
        cubicTo(
            center.x - width * 1.1f, center.y - width * 0.25f,
            center.x - width * 0.45f, center.y - width * 0.95f,
            center.x, center.y - width * 0.28f
        )
        cubicTo(
            center.x + width * 0.45f, center.y - width * 0.95f,
            center.x + width * 1.1f, center.y - width * 0.25f,
            center.x, center.y + width * 0.42f
        )
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawHappyEye(center: Offset, width: Float, blink: Float) {
    val path = Path().apply {
        moveTo(center.x - width / 2f, center.y)
        quadraticTo(center.x, center.y - width * 0.55f * blink, center.x + width / 2f, center.y)
    }
    drawPath(path = path, color = EyeGlow, style = Stroke(width = width * 0.16f))
}
