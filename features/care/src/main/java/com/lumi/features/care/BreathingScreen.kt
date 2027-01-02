package com.lumi.features.care

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.domain.model.Language
import kotlinx.coroutines.delay

/**
 * Screen 17: the breathing exercise.
 *
 * A circle that grows and shrinks with her breath, the word for what to do next, and a stop
 * button that always works. The durations are hers to pick, the sound is optional and off by
 * default, and the screen says plainly that this is a calm-down exercise and not a treatment.
 */
enum class BreathPhase { INHALE, HOLD, EXHALE }

/** Why the exercise is not running any more, so the screen can answer it instead of going quiet. */
enum class BreathOutcome { NONE, STOPPED, FINISHED }

/**
 * The soft sound, made on the phone: a short low tone with a fade, played once per phase change.
 *
 * It is generated rather than shipped as an audio file so it stays small and cannot be a clip of
 * someone else's recording. Off by default, and nothing else in the app makes a sound.
 */
private object BreathTone {
    private const val RATE = 22_050

    fun play(rising: Boolean, silent: Boolean): Boolean {
        // Silent mode wins over her toggle: on silent or vibrate the app makes no sound at all, and
        // the screen says so instead of pretending it played.
        if (silent) return false
        return runCatching {
            val length = (RATE * 0.35f).toInt()
            val samples = ShortArray(length)
            val base = if (rising) 392.0 else 294.0
            for (i in 0 until length) {
                val t = i.toDouble() / RATE
                val fade = kotlin.math.min(1.0, kotlin.math.min(i / (RATE * 0.05), (length - i) / (RATE * 0.12)))
                samples[i] = (kotlin.math.sin(2.0 * Math.PI * base * t) * 0.18 * 32767 * fade).toInt().toShort()
            }
            val track = android.media.AudioTrack.Builder()
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    android.media.AudioFormat.Builder()
                        .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            track.write(samples, 0, samples.size)
            track.setNotificationMarkerPosition(samples.size)
            track.setPlaybackPositionUpdateListener(object : android.media.AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: android.media.AudioTrack?) {
                    runCatching { t?.release() }
                }

                override fun onPeriodicNotification(t: android.media.AudioTrack?) = Unit
            })
            track.play()
            true
        }.getOrDefault(false)
    }
}


@Composable
fun BreathingScreen(
    language: Language,
    onBack: () -> Unit,
    soundOn: Boolean = false,
    onSoundChange: (Boolean) -> Unit = {}
) {
    val arabic = language == Language.ARABIC
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(BreathPhase.INHALE) }
    var minutes by remember { mutableStateOf(2) }
    var soundBlocked by remember { mutableStateOf(false) }
    // Vibration is a second, separate choice, and it uses haptics so the app needs no permission
    // and cannot buzz her phone when she did not ask. Both off is a real mode, not a failure.
    var vibrate by remember { mutableStateOf(false) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    var cycles by remember { mutableStateOf(0) }
    // "stopped" and "finished" are different: one is her choice, the other is the timer running out.
    var outcome by remember { mutableStateOf(BreathOutcome.NONE) }

    // Inhale four, hold four, exhale six: slow enough to be worth doing, short enough to finish.
    // Read live, so turning the sound on or off mid-exercise changes the next breath and does not
    // restart the cycle she is in the middle of.
    val soundNow by rememberUpdatedState(soundOn)
    val vibrateNow by rememberUpdatedState(vibrate)
    val context = androidx.compose.ui.platform.LocalContext.current
    val silentNow = remember(context) {
        val audio = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
        audio?.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL
    }

    LaunchedEffect(running, minutes) {
        if (!running) return@LaunchedEffect
        val limit = minutes * 60_000L / 14_000L
        while (running) {
            phase = BreathPhase.INHALE
            if (soundNow) {
                soundBlocked = !BreathTone.play(rising = true, silent = silentNow)
            }
            if (vibrateNow) haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            delay(4_000)
            phase = BreathPhase.HOLD
            delay(4_000)
            phase = BreathPhase.EXHALE
            if (soundNow) {
                soundBlocked = !BreathTone.play(rising = false, silent = silentNow)
            }
            delay(6_000)
            cycles += 1
            if (cycles >= limit) {
                running = false
                cycles = 0
                outcome = BreathOutcome.FINISHED
            }
        }
    }

    val scale by animateFloatAsState(
        targetValue = when {
            !running -> 0.62f
            phase == BreathPhase.INHALE -> 1f
            phase == BreathPhase.HOLD -> 1f
            else -> 0.62f
        },
        animationSpec = tween(durationMillis = if (phase == BreathPhase.EXHALE) 6_000 else 4_000),
        label = "breath"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            // The screen used to be a fixed column taller than the space between the title and the
            // tab bar, so the last row was drawn under the bar and read as an unlabelled switch.
            // It scrolls now, and it is short enough that nothing needs scrolling on a normal
            // phone: both rows and the start button sit above the bar.
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = if (arabic) "رجوع" else "Back", onClick = onBack)
            Spacer(Modifier.weight(1f))
        }
        Text(
            text = if (arabic) "تنفس معايا" else "Breathe with me",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (arabic) {
                "ده تمرين هدوء، مش علاج. لو حسيتي بضيق في النفس، قفي واطلبي مساعدة."
            } else {
                "This is a calm-down exercise, not a treatment. If your chest gets tight, stop and ask for help."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
            )
            Text(
                text = when {
                    !running -> if (arabic) "ابدئي" else "Start"
                    phase == BreathPhase.INHALE -> if (arabic) "شهيق" else "Breathe in"
                    phase == BreathPhase.HOLD -> if (arabic) "احبسي" else "Hold"
                    else -> if (arabic) "زفير" else "Breathe out"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
        }

        Text(
            text = if (arabic) "المدة" else "Duration",
            style = MaterialTheme.typography.titleSmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 5).forEach { option ->
                com.lumi.core.designsystem.component.SelectChip(
                    // One minute is a minute, two are two, and five is five: Arabic counts each.
                    text = when {
                        !arabic -> "$option min"
                        option == 1 -> "دقيقة"
                        option == 2 -> "دقيقتين"
                        else -> "$option دقايق"
                    },
                    selected = minutes == option,
                    onClick = { minutes = option }
                )
            }
        }
        // A switch, not a line about one: the sound is a thing she turns on and off, and the
        // state is readable without reading the sentence.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (arabic) "صوت خفيف مع كل نفس" else "A soft sound with each breath",
                style = MaterialTheme.typography.bodyLarge
            )
            androidx.compose.material3.Switch(
                checked = soundOn,
                onCheckedChange = { onSoundChange(it) }
            )
        }
        // The same shape as the sound above: two switches, two choices, both readable at a glance.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (arabic) "اهتزاز مع كل نفس" else "A vibration with each breath",
                style = MaterialTheme.typography.bodyLarge
            )
            androidx.compose.material3.Switch(
                checked = vibrate,
                onCheckedChange = { vibrate = it }
            )
        }
        if (soundOn && soundBlocked) {
            // Silent mode is the phone's choice and it wins; the screen says which one it is.
            Text(
                text = if (arabic) {
                    "التليفون على السايلنت، فالصوت مش بيشتغل. الاهتزاز بيفضل شغال لو حبيتي."
                } else {
                    "Your phone is on silent, so the tone stays quiet. Vibration still works if you want it."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!soundOn && !vibrate) {
            // Named, so "no sound and no vibration" reads as a choice she made, not a broken screen.
            Text(
                text = if (arabic) {
                    "بصري بس: الدايرة والكلمة بيكفّوا، والتليفون ساكت."
                } else {
                    "Visual only: the circle and the word are enough, and the phone stays quiet."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        if (running) {
            LumiPrimaryButton(
                text = if (arabic) "وقفي" else "Stop",
                onClick = {
                    running = false
                    cycles = 0
                    outcome = BreathOutcome.STOPPED
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        } else {
            LumiPrimaryButton(
                text = if (arabic) "ابدئي التنفس" else "Start breathing",
                onClick = {
                    cycles = 0
                    outcome = BreathOutcome.NONE
                    running = true
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (outcome != BreathOutcome.NONE && !running) {
            Spacer(Modifier.height(12.dp))
            LumiCard {
                Column {
                    Text(
                        text = when (outcome) {
                            BreathOutcome.STOPPED ->
                                if (arabic) "وقفتي. عادي جدًا." else "You stopped. That is fine."
                            else ->
                                if (arabic) "خلصت. إزيك دلوقتي؟" else "That is done. How are you now?"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (arabic) {
                            "تقدري تكملي دقيقة كمان، أو ترجعي، أو تختاري حاجة تانية تريّحك."
                        } else {
                            "You can do another minute, go back, or pick something else that helps."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LumiSecondaryButton(
                        text = if (arabic) "دقيقة كمان" else "One more minute",
                        onClick = {
                            minutes = 1
                            cycles = 0
                            outcome = BreathOutcome.NONE
                            running = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    LumiTextButton(
                        text = if (arabic) "خلاص، رجوع" else "That is enough, go back",
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/** Render entry point: the circle mid-exercise, no timers running. */
@Composable
fun BreathingPreview(language: Language) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        BreathingScreen(language = language, onBack = {})
    }
}

/** The screen with its language, for navigation. */
@Composable
fun BreathingScreenHost(
    onBack: () -> Unit,
    viewModel: CareViewModel = hiltViewModel(),
    soundViewModel: BreathingSettingsViewModel = hiltViewModel()
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    // Her sound choice is remembered across screens and restarts, and read here so the screen
    // itself stays a plain function that a preview can draw.
    val soundOn by soundViewModel.soundOn.collectAsStateWithLifecycle()
    BreathingScreen(
        language = language,
        onBack = onBack,
        soundOn = soundOn,
        onSoundChange = soundViewModel::setSound
    )
}
