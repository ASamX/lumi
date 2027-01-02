package com.lumi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.lumi.app.overlay.OverlayManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var overlayManager: OverlayManager

    override fun onCreate(savedInstanceState: Bundle?) {
        com.lumi.core.common.screenshot.ScreenshotOverrides.read(intent)
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent { LumiApp() }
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
