package com.lumi.app.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumi.core.designsystem.theme.LumiTheme
import com.lumi.domain.model.Language
import com.lumi.features.lumi.RobotLook
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The whole wardrobe in one picture.
 *
 * The screen is taller than a phone, so the ordinary renders only show its top. This draws it on a
 * tall canvas, which is the only way to check with the eye that every part is there, in order, with
 * nothing cut off and nothing twice.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h1800dp-xhdpi")
class RobotWardrobeTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theWholeWardrobeFits() {
        compose.setContent {
            LumiTheme(language = Language.ENGLISH) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    com.lumi.features.lumi.RobotCustomizationPreview(
                        look = RobotLook(color = "teal", accessory = "flower", outfit = "apron", greeting = "short"),
                        language = Language.ENGLISH
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("build/screenshots/119-wardrobe-whole-en.png")
    }
}
