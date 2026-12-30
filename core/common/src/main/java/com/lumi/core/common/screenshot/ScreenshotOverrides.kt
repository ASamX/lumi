package com.lumi.core.common.screenshot

import android.content.Intent
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiState

/**
 * Deterministic starting points for the CI screenshot run.
 *
 * Only adb can set these (`am start ... -e lumi_lang ar`), so a normal launch never sees them.
 * They exist so screenshots are reproducible instead of depending on taps at guessed
 * coordinates.
 */
object ScreenshotOverrides {

    var onboardingComplete: Boolean? = null
    var language: Language? = null
    var startTab: String? = null
    var robotState: LumiState? = null
    var onboardingStep: Int? = null

    fun read(intent: Intent?) {
        val extras = intent?.extras ?: return
        extras.getString("lumi_lang")?.let { code -> language = Language.fromCode(code) }
        if (extras.containsKey("lumi_onboarded")) {
            onboardingComplete = extras.getBoolean("lumi_onboarded")
        }
        extras.getString("lumi_tab")?.let { startTab = it }
        extras.getString("lumi_robot")?.let { value ->
            robotState = LumiState.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        }
        if (extras.containsKey("lumi_step")) {
            onboardingStep = extras.getInt("lumi_step", 0)
        }
    }
}
