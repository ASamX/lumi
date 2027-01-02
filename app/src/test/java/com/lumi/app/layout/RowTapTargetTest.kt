package com.lumi.app.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.lumi.core.designsystem.component.LINK_ROW_TAG
import com.lumi.core.designsystem.component.LumiLinkRow
import com.lumi.core.designsystem.theme.LumiTheme
import com.lumi.domain.model.Language
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A row that leads somewhere is tapped on the row, not on the small mark at its end.
 *
 * He tapped the settings rows and nothing happened, because only the chevron responded. One shared
 * row now carries the click across its whole width. These two checks hold it there and nothing
 * more: the row's tap target spans the row, and on the settings screen the row itself is the thing
 * that is clickable.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class RowTapTargetTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theRowsTapTargetSpansTheRow() {
        compose.setContent {
            LumiTheme(language = Language.ENGLISH) {
                Box(Modifier.fillMaxSize()) {
                    LumiLinkRow(title = "Privacy", subtitle = "What leaves the phone", onClick = {})
                }
            }
        }
        val row = compose.onNodeWithTag(LINK_ROW_TAG)
        row.assertHasClickAction()
        val rowWidth = row.fetchSemanticsNode().boundsInRoot.width
        val screenWidth = compose.onRoot().fetchSemanticsNode().size.width.toFloat()
        // The card is inset from the screen edge, so the row is most of the width rather than all
        // of it. A chevron is about a tenth of the width and fails this by a wide margin.
        assertTrue(
            "the tap target is ${rowWidth.toInt()} of ${screenWidth.toInt()} wide, so it is not the row",
            rowWidth >= screenWidth * 0.85f
        )
    }

    @Test
    fun theSettingsRowsAreTheThingThatIsTapped() {
        compose.setContent {
            LumiTheme(language = Language.ENGLISH) {
                com.lumi.features.home.SettingsPreview(
                    state = com.lumi.features.home.SettingsState(language = Language.ENGLISH)
                )
            }
        }
        compose.onNodeWithText("How Lumi looks").assertHasClickAction()
    }
}
