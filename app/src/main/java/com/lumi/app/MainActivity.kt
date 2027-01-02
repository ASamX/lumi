package com.lumi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.lumi.app.overlay.OverlayManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var overlayManager: OverlayManager

    @Inject
    lateinit var preferencesRepository: com.lumi.domain.repository.PreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        val createStart = android.os.SystemClock.uptimeMillis()
        com.lumi.core.common.screenshot.ScreenshotOverrides.read(intent)
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Her language is on disk, and it has to be known before the first frame that draws text: a
        // screen that seeds from a guess draws in the wrong language and then swaps under her, which
        // is what made the Care screen flash Arabic before English on an English phone.
        //
        // It used to be read with a blocking call on the main thread, which bought the fix with
        // startup time. Now the system splash is simply held until the value has been read off the
        // main thread, so the first composed frame already has it and nothing waits on the disk.
        // A plain flag: the splash screen polls this condition every frame, so it needs no
        // snapshot state to be seen.
        var languageKnown = false
        splash.setKeepOnScreenCondition { !languageKnown }
        lifecycleScope.launch {
            com.lumi.core.common.AppLanguage.current = preferencesRepository.observe().first().language
            languageKnown = true
        }
        com.lumi.core.common.AppTimings.attach(this)
        setContent { LumiApp() }
        // The first frame is drawn by the traversal this post is queued behind, so this is the
        // launch as she experiences it rather than as the code sees it.
        window.decorView.post {
            val now = android.os.SystemClock.uptimeMillis()
            if (savedInstanceState == null) {
                com.lumi.core.common.AppTimings.recordColdStart(
                    now - android.os.Process.getStartUptimeMillis()
                )
            } else {
                com.lumi.core.common.AppTimings.recordWarmStart(now - createStart)
            }
        }
        // Two seconds after the first frame the launch has settled. If the app dies before this
        // marker is written, the next launch knows it is recovering and opens somewhere safe.
        lifecycleScope.launch {
            kotlinx.coroutines.delay(2_000)
            com.lumi.app.CrashLog.markLaunchOk(this@MainActivity)
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-check the bubble every time she comes back: a new day, a new permission, a new
        // period day all change the answer, and the check costs one estimate.
        lifecycleScope.launch { overlayManager.refresh() }
    }
}
