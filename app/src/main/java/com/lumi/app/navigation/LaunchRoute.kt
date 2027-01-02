package com.lumi.app.navigation

/**
 * Where the app opens.
 *
 * It opens on the tab she was last on, unless the previous launch died before it settled. Then it
 * opens on Home: a crash on one tab must never become an app that cannot be opened, because the
 * way out of a crash is inside the app.
 */
object LaunchRoute {

    const val HOME = "home"

    fun start(lastTab: String?, crashedLastLaunch: Boolean, knownTabs: Set<String>): String {
        if (crashedLastLaunch) return HOME
        return lastTab?.takeIf { it in knownTabs } ?: HOME
    }
}
