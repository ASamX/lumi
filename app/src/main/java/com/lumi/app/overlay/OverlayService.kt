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
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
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
import com.lumi.core.designsystem.theme.LumiTheme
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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var windowManager: WindowManager
    private var view: ComposeView? = null
    private var owner: OverlayLifecycleOwner? = null
    private lateinit var params: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        // The bubble is the least important thing in the app and must never be the reason it
        // closes: if anything here fails, the service stops itself and the app carries on.
        val built = runCatching {
            startForeground(NOTIFICATION_ID, buildNotification())
            windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            showBubble()
        }
        if (built.isFailure) {
            android.util.Log.e("LumiOverlay", "the bubble could not start", built.exceptionOrNull())
            runCatching { stopSelf() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showBubble() {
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
                // The bubble is the same Lumi: her colour of choice is hers, and so is the extra.
                val accessoryKey by settings.accessory.collectAsState(initial = "none")
                val colourKey by settings.colour.collectAsState(initial = "default")
                val outfitKey by settings.outfit.collectAsState(initial = "none")
                LumiTheme(language = Language.ENGLISH) {
                    LumiOverlayBubble(
                        state = LumiState.IDLE,
                        accessory = com.lumi.core.designsystem.component.robotAccessoryFor(accessoryKey),
                        palette = com.lumi.core.designsystem.component.robotPaletteFor(colourKey),
                        outfit = com.lumi.core.designsystem.component.robotOutfitFor(outfitKey)
                    )
                }
            }
            setOnTouchListener(makeTouchListener())
        }
        view = compose
        runCatching { windowManager.addView(compose, params) }

        // Restore where she last put it.
        scope.launch {
            settings.state.collect { state ->
                if (state.x != params.x || state.y != params.y) {
                    params.x = state.x
                    params.y = state.y
                    view?.let { runCatching { windowManager.updateViewLayout(it, params) } }
                }
            }
        }
    }

    private fun makeTouchListener(): android.view.View.OnTouchListener {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        var downAt = 0L
        return android.view.View.OnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                    downAt = System.currentTimeMillis()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (abs(dx) > 12 || abs(dy) > 12) dragging = true
                    if (dragging) {
                        params.x = startX + dx.roundToInt()
                        params.y = startY + dy.roundToInt()
                        view?.let { runCatching { windowManager.updateViewLayout(it, params) } }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        scope.launch { settings.setPosition(params.x, params.y) }
                    } else if (System.currentTimeMillis() - downAt > 600) {
                        // A long press puts her away for the rest of today.
                        scope.launch {
                            settings.hideForToday(LocalDate.now())
                            stopSelf()
                        }
                    } else {
                        openApp()
                    }
                    true
                }
                else -> false
            }
        }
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
    }
}
