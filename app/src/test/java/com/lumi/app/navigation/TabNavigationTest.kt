package com.lumi.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A tab tap goes to that tab, from anywhere.
 *
 * He was inside Settings, tapped Home, and nothing happened: the tab restored the saved back stack,
 * which held the screen he was trying to leave. These tests drive a real NavHost with the same
 * helper the bottom bar uses.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TabNavigationTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var nav: NavHostController

    private fun host() {
        compose.setContent {
            nav = rememberNavController()
            Box(Modifier.fillMaxSize()) {
                NavHost(navController = nav, startDestination = "home") {
                    composable("home") { Text("home") }
                    composable("cycle") { Text("cycle") }
                    composable("nourish") { Text("nourish") }
                    composable("care") { Text("care") }
                    composable("lumi") { Text("lumi") }
                    composable("settings") { Text("settings") }
                    composable("care/breathing") { Text("breathing") }
                }
            }
        }
    }

    private fun current(): String? = nav.currentBackStackEntry?.destination?.route

    @Test
    fun aTabTapFromASecondaryScreenLandsOnThatTab() {
        host()
        compose.runOnIdle { nav.navigate("settings") }
        compose.waitForIdle()
        assertEquals("settings", current())

        compose.runOnIdle { nav.navigateToTab("home") }
        compose.waitForIdle()
        assertEquals("Home from settings", "home", current())
    }

    @Test
    fun everyTabLandsFromEverySecondaryScreen() {
        host()
        listOf("settings", "care/breathing").forEach { secondary ->
            listOf("home", "cycle", "nourish", "care", "lumi").forEach { tab ->
                compose.runOnIdle {
                    nav.navigate(secondary)
                }
                compose.waitForIdle()
                assertEquals("setup: $secondary", secondary, current())

                compose.runOnIdle { nav.navigateToTab(tab) }
                compose.waitForIdle()
                assertEquals("$tab from $secondary", tab, current())
            }
        }
    }

    @Test
    fun tappingTheTabSheIsAlreadyOnStaysOnIt() {
        host()
        compose.runOnIdle { nav.navigate("cycle") }
        compose.waitForIdle()
        compose.runOnIdle { nav.navigateToTab("cycle") }
        compose.waitForIdle()
        assertEquals("cycle", current())
    }
}
