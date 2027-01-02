package com.lumi.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.graphics.Rect
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.lumi.app.MainActivity
import com.lumi.app.R
import com.lumi.core.designsystem.component.LumiOverlayBubble
import com.lumi.core.designsystem.component.LumiOverlaySpeech
import com.lumi.core.designsystem.theme.LumiTheme
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PERSONALITY
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Keeps the robot on top of whatever she is doing, on period days only.
 *
 * The service is quiet on purpose: a still bubble, no animation, no polling. It is stopped the
 * moment the day stops being a period day, the switch is turned off, or she waves it away.
 */
@AndroidEntryPoint
class OverlayService : Service() {

    @Inject
    lateinit var settings: OverlaySettings

    @Inject
    lateinit var conversation: com.lumi.domain.usecase.LumiConversationEngine

    @Inject
    lateinit var preferences: com.lumi.data.local.prefs.PreferencesDataSource

    @Inject
    lateinit var getCycleEstimate: com.lumi.domain.usecase.GetCycleEstimateUseCase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var windowManager: WindowManager
    private var view: ComposeView? = null
    private var owner: OverlayLifecycleOwner? = null
    private lateinit var params: WindowManager.LayoutParams
    // Once she has dragged it, the stored position stops being the authority for this run.
    private var userMoved = false
    // What Lumi is saying right now, if anything, and how far the window was lifted to make room.
    private val speech = MutableStateFlow<String?>(null)
    private val pressed = MutableStateFlow(false)
    private var speechLift = 0
    private var attached = false

    override fun onCreate() {
        super.onCreate()
        // The bubble is the least important thing in the app and must never be the reason it
        // closes: if anything here fails, the service stops itself and the app carries on.
        val built = runCatching {
            startForeground(NOTIFICATION_ID, buildNotification())
            windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            prepareBubble()
            scope.launch { askOnPeriodDays() }
        }
        if (built.isFailure) {
            android.util.Log.e("LumiOverlay", "the bubble could not start", built.exceptionOrNull())
            runCatching { stopSelf() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * The bubble is not a permanent thing on her screen. On a period day the service puts the robot
     * and its question up once in each of the day's four slots and takes them away again; on any
     * other day nothing is ever shown, and between appearances there is nothing to see or drag.
     */
    private suspend fun askOnPeriodDays() {
        while (true) {
            runCatching { askIfDue() }
            kotlinx.coroutines.delay(60_000)
        }
    }

    private suspend fun askIfDue() {
        val now = java.time.LocalTime.now()
        val today = LocalDate.now()
        // Waking hours only. Anything that would land in the night waits for the morning slot.
        if (now.hour < WAKE_HOUR || now.hour >= SLEEP_HOUR) {
            hideBubble()
            return
        }
        val slot = slotFor(now.hour) ?: return
        if (slot in settings.askedSlots(today)) return
        val phase = runCatching { getCycleEstimate().first().phase }
            .getOrDefault(com.lumi.domain.model.CyclePhase.UNKNOWN)
        // Outside the period there is no bubble at all.
        if (phase != com.lumi.domain.model.CyclePhase.MENSTRUAL) {
            hideBubble()
            return
        }
        showForSlot(slot, today)
    }

    /** Morning, midday, afternoon, evening: four slots, one appearance each. */
    private fun slotFor(hour: Int): String? = when (hour) {
        in 8..11 -> "morning"
        in 12..14 -> "midday"
        in 15..17 -> "afternoon"
        in 18..21 -> "evening"
        else -> null
    }

    private suspend fun showForSlot(slot: String, today: LocalDate) {
        if (attached) return
        val prefs = runCatching { preferences.data.first() }.getOrNull()
        val personality = com.lumi.domain.model.LumiPersonality.entries
            .firstOrNull { it.name.equals(prefs?.get(PERSONALITY) ?: "", true) }
            ?: com.lumi.domain.model.LumiPersonality.GENTLE
        val time = when (slot) {
            "morning" -> com.lumi.domain.model.CheckInTime.MORNING
            "midday", "afternoon" -> com.lumi.domain.model.CheckInTime.AFTERNOON
            else -> com.lumi.domain.model.CheckInTime.EVENING
        }
        val reply = runCatching {
            conversation.checkInMessage(
                time = time,
                phase = com.lumi.domain.model.CyclePhase.MENSTRUAL,
                alreadyCheckedInToday = false,
                personality = personality
            )
        }.getOrNull() ?: return
        speech.value = reply.text(Language.ENGLISH)
        runCatching { windowManager.addView(view, params) }
        attached = true
        settings.markAsked(today, slot)
        // It sits for a while and then goes, whether or not she touched it.
        scope.launch {
            kotlinx.coroutines.delay(SHOW_FOR_MS)
            hideBubble()
        }
    }

    private fun hideBubble() {
        if (!attached) {
            speech.value = null
            return
        }
        runCatching { windowManager.removeView(view) }
        attached = false
        speech.value = null
        if (speechLift != 0) {
            params.y += speechLift
            speechLift = 0
        }
    }

    private fun prepareBubble() {
        val current = settings.state
        val startX = 24
        val startY = 400
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = startX
            y = startY
        }

        val lifecycleOwner = OverlayLifecycleOwner().also { it.start() }
        owner = lifecycleOwner

        val compose = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                // Touch is handled inside Compose. A listener on the ComposeView itself never sees
                // the events: the Compose child takes them first, which is why the bubble could not
                // be dragged and a tap did nothing.
                val gesture = Modifier
                    .pointerInput(Unit) {
                        detectTapGestures(
                            // One tap and the robot and her line are there together, animated. While
                            // she is talking, a tap on the robot opens Lumi. No long press, and the
                            // bubble itself takes no taps, so a second tap cannot be swallowed.
                            onPress = {
                                pressed.value = true
                                tryAwaitRelease()
                                pressed.value = false
                            },
                            // The robot and its line are up together; touching either opens Lumi.
                            onTap = {
                                openApp()
                                hideBubble()
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { scope.launch { settings.setPosition(params.x, params.y) } }
                        ) { change, drag ->
                            change.consume()
                            moveBubbleBy(drag.x, drag.y)
                        }
                    }
                // The bubble is the same Lumi: her colour of choice is hers, and so is the extra.
                val accessoryKey by settings.accessory.collectAsState(initial = "none")
                val colourKey by settings.colour.collectAsState(initial = "default")
                val outfitKey by settings.outfit.collectAsState(initial = "none")
                LumiTheme(language = Language.ENGLISH) {
                    val line by speech.collectAsState()
                    val held by pressed.collectAsState()
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        line?.let { said ->
                            LumiOverlaySpeech(
                                text = said,
                                modifier = Modifier
                                    .pointerInput(Unit) {
                                        detectTapGestures {
                                            openApp()
                                            hideBubble()
                                        }
                                    }
                                    .onSizeChanged { size -> liftWindowFor(size.height) }
                            )
                        }
                        LumiOverlayBubble(
                            state = if (line != null) LumiState.GREETING else LumiState.IDLE,
                            animate = line != null,
                            pressed = held,
                            modifier = gesture,
                            accessory = com.lumi.core.designsystem.component.robotAccessoryFor(accessoryKey),
                            palette = com.lumi.core.designsystem.component.robotPaletteFor(colourKey),
                            outfit = com.lumi.core.designsystem.component.robotOutfitFor(outfitKey)
                        )
                    }
                }
            }
        }
        view = compose

        // Restore where she last put it.
        scope.launch {
            settings.state.collect { state ->
                if (!userMoved && (state.x != params.x || state.y != params.y)) {
                    params.x = state.x
                    params.y = state.y
                    view?.let { runCatching { windowManager.updateViewLayout(it, params) } }
                }
            }
        }
    }

    /** Moves the bubble by a drag and keeps it on the screen rather than under the edge. */
    private fun moveBubbleBy(dx: Float, dy: Float) {
        userMoved = true
        params.x += dx.roundToInt()
        params.y += dy.roundToInt()
        clampIntoWindow()
        view?.let { runCatching { windowManager.updateViewLayout(it, params) } }
    }

    /** Never lets her park the bubble where the system's edge gesture would swallow it. */
    private fun clampIntoWindow() {
        val bounds = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds
        } else {
            @Suppress("DEPRECATION")
            Rect(0, 0, resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)
        }
        val width = view?.width ?: 0
        val height = view?.height ?: 0
        val margin = (8 * resources.displayMetrics.density).roundToInt()
        params.x = params.x.coerceIn(margin, (bounds.width() - width - margin).coerceAtLeast(margin))
        params.y = params.y.coerceIn(margin, (bounds.height() - height - margin).coerceAtLeast(margin))
    }

    private fun openApp() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
    }

    private fun buildNotification(): Notification {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = getString(R.string.overlay_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_lumi)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    override fun onDestroy() {
        view?.let { runCatching { windowManager.removeView(it) } }
        view = null
        owner?.stop()
        owner = null
        scope.cancel()
        super.onDestroy()
    }

    private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

        fun start() {
            controller.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun stop() {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }

    private companion object {
        const val CHANNEL_ID = "lumi_overlay"
        const val NOTIFICATION_ID = 42
        const val WAKE_HOUR = 8
        const val SLEEP_HOUR = 22
        const val SHOW_FOR_MS = 45_000L
    }
}
