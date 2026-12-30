package com.lumi.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.features.care.CareScreen
import com.lumi.features.cycle.CycleScreen
import com.lumi.features.home.HomeScreen
import com.lumi.features.lumi.LumiScreen
import com.lumi.features.nourish.NourishScreen

private enum class Tab(val route: String, val icon: ImageVector) {
    HOME("home", Icons.Rounded.Home),
    CYCLE("cycle", Icons.Rounded.CalendarMonth),
    NOURISH("nourish", Icons.Rounded.LocalCafe),
    CARE("care", Icons.Rounded.Spa),
    LUMI("lumi", Icons.Rounded.SmartToy)
}

@Composable
fun MainScaffold(startRoute: String? = null, onTabSelected: (String) -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            LumiNavigationBar(currentRoute = currentRoute) { route ->
                onTabSelected(route)
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startRoute?.takeIf { route -> Tab.entries.any { it.route == route } }
                ?: Tab.HOME.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Tab.HOME.route) { HomeScreen() }
            composable(Tab.CYCLE.route) { CycleScreen() }
            composable(Tab.NOURISH.route) { NourishScreen() }
            composable(Tab.CARE.route) { CareScreen() }
            composable(Tab.LUMI.route) { LumiScreen() }
        }
    }
}

/** The app's bottom navigation bar, shared by the running app and the rendered previews. */
@Composable
fun LumiNavigationBar(currentRoute: String?, onSelect: (String) -> Unit) {
    val strings = LocalLumiStrings.current
    NavigationBar {
        Tab.entries.forEach { tab ->
            val label = when (tab) {
                Tab.HOME -> strings.tabHome
                Tab.CYCLE -> strings.tabCycle
                Tab.NOURISH -> strings.tabNourish
                Tab.CARE -> strings.tabCare
                Tab.LUMI -> strings.tabLumi
            }
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onSelect(tab.route) },
                icon = { Icon(imageVector = tab.icon, contentDescription = label) },
                label = { Text(text = label) }
            )
        }
    }
}
