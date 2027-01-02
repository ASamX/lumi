package com.lumi.app.overlay

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.overlay.OverlayController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.lumi.domain.usecase.GetCycleEstimateUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Decides whether the robot should be on screen outside the app.
 *
 * It is on only when all four hold: she turned it on, she has not waved it away today, today is
 * a period day according to the same estimate the app shows her, and Android has granted the
 * draw-over-other-apps permission. Anything else and the service is stopped.
 */
@Singleton
class OverlayManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: OverlaySettings,
    private val getCycleEstimate: GetCycleEstimateUseCase
) : OverlayController {

    override val enabled: Flow<Boolean> = settings.state.map { it.enabled }

    fun canDrawOverOtherApps(): Boolean = Settings.canDrawOverlays(context)

    suspend fun refresh() {
        // A launch that follows a crash does not start the bubble: if the overlay is what died,
        // starting it again would keep the app shut. The check reads a file, so it runs off the
        // main thread: this is called on every resume, and a disk read there is felt as a stutter
        // when she comes back to the app.
        val crashedLastLaunch = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.lumi.app.CrashLog.previousLaunchCrashed(context)
        }
        if (crashedLastLaunch) {
            runCatching { context.stopService(Intent(context, OverlayService::class.java)) }
            return
        }
        val state = settings.state.first()
        val today = LocalDate.now()
        val estimate = runCatching { getCycleEstimate().first() }.getOrNull()
        val periodDay = estimate?.phase == CyclePhase.MENSTRUAL
        val wanted = state.enabled &&
            !state.isHiddenToday(today) &&
            periodDay &&
            canDrawOverOtherApps()

        val intent = Intent(context, OverlayService::class.java)
        runCatching {
            if (wanted) context.startForegroundService(intent) else context.stopService(intent)
        }.onFailure { Log.w("LumiOverlay", "overlay toggle failed: ${it.message}") }
    }

    override suspend fun setEnabled(enabled: Boolean) {
        settings.setEnabled(enabled)
        refresh()
    }

    override suspend fun hideForToday() {
        settings.hideForToday(LocalDate.now())
        refresh()
    }
}
