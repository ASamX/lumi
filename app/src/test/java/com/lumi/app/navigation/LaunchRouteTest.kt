package com.lumi.app.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The app must always open. A crash on one tab became a crash loop because the app opened straight
 * back into that tab; this is the rule that stops it, and it is a rule rather than a line inside a
 * composable so it can be checked.
 */
class LaunchRouteTest {

    private val tabs = setOf("home", "cycle", "nourish", "care", "lumi")

    @Test
    fun itOpensOnTheTabSheWasOn() {
        assertEquals("care", LaunchRoute.start("care", crashedLastLaunch = false, knownTabs = tabs))
    }

    @Test
    fun aLaunchAfterACrashOpensOnHome() {
        assertEquals("home", LaunchRoute.start("care", crashedLastLaunch = true, knownTabs = tabs))
    }

    @Test
    fun aTabThatNoLongerExistsOpensOnHome() {
        assertEquals("home", LaunchRoute.start("sleep", crashedLastLaunch = false, knownTabs = tabs))
        assertEquals("home", LaunchRoute.start(null, crashedLastLaunch = false, knownTabs = tabs))
    }
}
