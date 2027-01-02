package com.lumi.app.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination

/**
 * What a tap on a tab does, from wherever she is.
 *
 * A tab tap always lands on that tab's root. It used to restore the tab's saved back stack, and
 * the saved stack could hold the secondary screen she was on, so tapping Home from Settings put
 * her back on Settings and the tab looked dead. Nothing is saved on the way out and nothing is
 * restored on the way in: one tap, one tab, its first screen.
 */
fun NavController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = false }
        launchSingleTop = true
        restoreState = false
    }
}
