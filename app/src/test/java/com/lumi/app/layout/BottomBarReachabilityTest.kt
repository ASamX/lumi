package com.lumi.app.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.lumi.app.navigation.LumiNavigationBar
import com.lumi.core.designsystem.theme.LumiTheme
import com.lumi.domain.model.Language
import com.lumi.features.care.BreathingPreview
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The tab bar sits over the bottom of every tab screen, so the last row of a screen has to end
 * above it.
 *
 * The breathing screen did not: it was a fixed column taller than the space it had, the last row
 * was drawn underneath the tab bar, and on a real phone that read as two unlabelled switches. The
 * screenshots never caught it because they rendered the screen without the bar. These tests draw
 * the real frame, bar included, on a phone-sized window.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class BottomBarReachabilityTest {

    @get:Rule
    val compose = createComposeRule()

    private fun tabFrame(language: Language, content: @Composable () -> Unit) {
        compose.setContent {
            LumiTheme(language = language) {
                Scaffold(
                    bottomBar = { LumiNavigationBar(currentRoute = "care", onSelect = {}) }
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) { content() }
                }
            }
        }
    }

    @Test
    fun bothBreathingSwitchesAndTheirLabelsSitAboveTheTabBar() {
        tabFrame(Language.ENGLISH) { BreathingPreview(Language.ENGLISH) }

        compose.onNodeWithText("A soft sound with each breath").assertIsDisplayed()
        compose.onNodeWithText("A vibration with each breath").assertIsDisplayed()
        compose.onNodeWithText("Start breathing").assertIsDisplayed()
    }

    @Test
    fun theSameOnTheArabicScreen() {
        tabFrame(Language.ARABIC) { BreathingPreview(Language.ARABIC) }

        compose.onNodeWithText("صوت خفيف مع كل نفس").assertIsDisplayed()
        compose.onNodeWithText("اهتزاز مع كل نفس").assertIsDisplayed()
        compose.onNodeWithText("ابدئي التنفس").assertIsDisplayed()
    }

    /** A small phone: the start button must be reachable, even if the screen has to scroll. */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi")
    fun onASmallPhoneTheStartButtonIsStillReachable() {
        tabFrame(Language.ENGLISH) { BreathingPreview(Language.ENGLISH) }

        compose.onNodeWithText("Start breathing").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("A vibration with each breath").performScrollTo().assertIsDisplayed()
    }
}
