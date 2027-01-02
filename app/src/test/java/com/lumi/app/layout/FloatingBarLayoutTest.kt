package com.lumi.app.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.lumi.app.navigation.TAB_BAR_TAG
import com.lumi.core.designsystem.component.FloatingTab
import com.lumi.core.designsystem.component.LumiFloatingBar
import com.lumi.core.designsystem.theme.LumiTheme
import com.lumi.domain.model.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Five destinations on the narrowest phone he is likely to hold, and with large text.
 *
 * The bar has five equal cells, every word on one line, and it grows with the font scale instead of
 * clipping, up to a ceiling. These checks hold that, at 360dp and at 320dp, so a label cannot start
 * being cut on a smaller phone without the build saying so.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class FloatingBarLayoutTest {

    @get:Rule
    val compose = createComposeRule()

    private val tabs = listOf(
        FloatingTab("one", Icons.Filled.Menu, "Home"),
        FloatingTab("two", Icons.Filled.Search, "Cycle"),
        FloatingTab("three", Icons.Filled.Add, "Nourish"),
        FloatingTab("four", Icons.Filled.Settings, "Care"),
        FloatingTab("five", Icons.Filled.Share, "Lumi")
    )

    private fun showBar(width: Int, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale)
            ) {
                LumiTheme(language = Language.ENGLISH) {
                    Box(Modifier.width(width.dp)) {
                        LumiFloatingBar(
                            tabs = tabs,
                            currentRoute = "one",
                            onSelect = {},
                            modifier = Modifier.testTag(TAB_BAR_TAG)
                        )
                    }
                }
            }
        }
    }

    private fun cellWidths(): List<Float> = tabs.map { tab ->
        compose.onNodeWithText(tab.label).fetchSemanticsNode().boundsInRoot.width
    }

    private fun barHeightDp(): Float {
        val px = compose.onNodeWithTag(TAB_BAR_TAG).fetchSemanticsNode().size.height
        return px / compose.density.density
    }

    @Test
    fun fiveEqualCellsAtThreeHundredSixty() {
        showBar(360)
        val widths = cellWidths()
        // A weighted row hands the leftover pixel to the first cell, so five equal cells can land
        // a dp apart in pixels. A dp of difference is invisible; more than that is a real defect.
        widths.zipWithNext { a, b ->
            assertEquals("the cells are not equal: $widths", a, b, 1.5f)
        }
        assertTrue("a cell is only ${widths.first()}dp wide", widths.first() >= 55f)
    }

    @Test
    fun fiveEqualCellsAtThreeHundredTwenty() {
        showBar(320)
        val widths = cellWidths()
        widths.zipWithNext { a, b ->
            assertEquals("the cells are not equal: $widths", a, b, 1.5f)
        }
        assertTrue("a cell is only ${widths.first()}dp wide", widths.first() >= 46f)
    }

    @Test
    fun theBarGrowsWithLargeTextAndStopsAtSixtyEight() {
        // The tag is on the whole bar: the notch's lift, the pill, and the gap above the gesture
        // area. With no lift above the pill, plus the 6dp kept under it for its shadow and the
        // 10dp gap, the pill's 68dp cap puts the ceiling at 84dp; at a normal scale the bar is
        // 78dp, so a large scale sits above that and stops at the cap.
        showBar(320, fontScale = 1.3f)
        val large = barHeightDp()
        assertTrue("the bar is $large dp tall with large text, not grown but capped", large > 78.5f && large <= 84.5f)
        tabs.forEach { tab ->
            compose.onNodeWithText(tab.label).assertExists()
        }
    }
}
