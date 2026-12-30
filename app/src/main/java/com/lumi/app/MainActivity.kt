package com.lumi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        com.lumi.core.common.screenshot.ScreenshotOverrides.read(intent)
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent { LumiApp() }
    }
}
