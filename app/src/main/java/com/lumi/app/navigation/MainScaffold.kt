package com.lumi.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.features.care.CareScreen
import com.lumi.features.cycle.CycleScreen
import com.lumi.features.cycle.PeriodDetailsScreen
import com.lumi.features.home.CheckInScreen
import com.lumi.features.home.HomeScreen
import com.lumi.features.lumi.LumiScreen
import com.lumi.features.nourish.NourishScreen

const val TAB_BAR_TAG = "lumi-tab-bar"

/** Space every screen keeps between its last row and the top of the bar's hill. */
private val BAR_CLEARANCE = 16.dp

private const val CHECK_IN_ROUTE = "checkin"
private const val ACCOUNT_ROUTE = "account"
private const val MEMORY_ROUTE = "account/memory"
private const val INSIGHTS_ROUTE = "account/memory/insights"
private const val TAKE_CARE_ROUTE = "care/take-care"
private const val BREATHING_ROUTE = "care/breathing"
private const val JOURNAL_ROUTE = "care/journal"
private const val COMFORT_ROUTE = "care/comfort"
private const val VISIT_SUMMARY_ROUTE = "care/visit-summary"
private const val VISIT_PREP_ROUTE = "care/visit-prep"
private const val ROBOT_ROUTE = "lumi/look"
private const val PERSONAL_INSIGHTS_ROUTE = "account/insights"
private const val PRIVACY_ROUTE = "account/privacy"
private const val APP_LOCK_ROUTE = "settings/app-lock"
private const val HELP_ROUTE = "help"
private const val LIBRARY_ROUTE = "library"
private const val SEARCH_ROUTE = "search"
private const val SETTINGS_ROUTE = "settings"
private const val CRASH_ROUTE = "settings/crash"
private const val NOTIFICATIONS_ROUTE = "settings/notifications"
private const val LIBRARY_ARTICLE_ROUTE = "library/{id}"
private const val PERIOD_ROUTE = "cycle/period/{entryId}"

private enum class Tab(
    val route: String,
    val icon: ImageVector?,
    /** The filled silhouette the tab shows while it is the one she is on. */
    val activeIcon: ImageVector?
) {
    HOME("home", com.lumi.core.designsystem.component.TabHomeOutline, com.lumi.core.designsystem.component.TabHomeFilled),
    CYCLE("cycle", com.lumi.core.designsystem.component.TabCycleOutline, com.lumi.core.designsystem.component.TabCycleFilled),
    NOURISH("nourish", com.lumi.core.designsystem.component.TabNourishOutline, com.lumi.core.designsystem.component.TabNourishFilled),
    // Care keeps the stock glyph it had before; the other four are drawn in the design system.
    CARE("care", Icons.Outlined.Spa, Icons.Filled.Spa),
    // The Lumi tab draws the app's own robot character, so it carries no glyph of its own.
    LUMI("lumi", null, null)
}

/** The tabs the app knows about, so a saved route can be checked before it is used. */
fun knownTabs(): Set<String> = Tab.entries.map { it.route }.toSet()

@Composable
fun MainScaffold(startRoute: String? = null, onTabSelected: (String) -> Unit = {}) {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current
    // The crash file is her data leaving the phone, so the row opens the file itself first. What
    // she reads on that screen is exactly what the share sheet carries.
    val shareLastCrash: () -> Unit = { navController.navigate(CRASH_ROUTE) }
    val shareCrashFile: (String) -> Unit = { trace ->
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, trace)
        }
        runCatching { context.startActivity(android.content.Intent.createChooser(send, null)) }
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // A secondary screen pushed on top of a tab has no tab of its own, so the bar keeps showing the
    // tab she came from rather than sliding back to Home behind her.
    var shownTab by rememberSaveable { mutableStateOf(Tab.HOME.route) }
    // A tab tap is measured from the tap to the destination being composed, and shown on the
    // About row, so "it feels slow" has a number instead of a hunch.
    var tabTapAt by remember { mutableStateOf(0L) }
    androidx.compose.runtime.LaunchedEffect(currentRoute) {
        if (tabTapAt > 0L) {
            com.lumi.core.common.AppTimings.recordTabSwitch(
                android.os.SystemClock.uptimeMillis() - tabTapAt
            )
            tabTapAt = 0L
        }
    }
    if (currentRoute != null && Tab.entries.any { it.route == currentRoute }) shownTab = currentRoute

    Scaffold(
        bottomBar = {
            LumiNavigationBar(
                currentRoute = shownTab,
                onSelect = { route ->
                    tabTapAt = android.os.SystemClock.uptimeMillis()
                    onTabSelected(route)
                    navController.navigateToTab(route)
                }
            )
        }
    ) { padding ->
        // The five tab screens keep their state for as long as the app is on screen.
        //
        // A tab tap used to destroy the screen she left and build the new one from scratch, view
        // model included, so every switch re-ran that screen's queries and decrypted its rows
        // again. Her data is read once now: the view models belong to this screen's owner, not to
        // the tab's own back stack entry, so switching tabs shows what is already loaded.
        val tabOwner = checkNotNull(
            androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner.current
        ) { "the tab screens need an owner to keep their state" }
        NavHost(
            navController = navController,
            startDestination = startRoute?.takeIf { route -> Tab.entries.any { it.route == route } }
                ?: Tab.HOME.route,
            // The bar's box already includes the hill, and this keeps every screen's last row clear
            // of its highest point rather than touching it, on every screen rather than one at a time.
            modifier = Modifier.padding(padding).padding(bottom = BAR_CLEARANCE)
        ) {
            composable(Tab.HOME.route) {
                HomeScreen(
                    viewModel = androidx.hilt.navigation.compose.hiltViewModel(tabOwner),
                    onOpenCheckIn = { navController.navigate(CHECK_IN_ROUTE) },
                    onOpenAccount = { navController.navigate(ACCOUNT_ROUTE) },
                    onOpenHelp = { navController.navigate(HELP_ROUTE) },
                    onOpenSearch = { navController.navigate(SEARCH_ROUTE) },
                    onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                    onOpenBreathing = { navController.navigate(BREATHING_ROUTE) },
                    onShareLastCrash = shareLastCrash
                )
            }
            composable(ACCOUNT_ROUTE) {
                com.lumi.features.home.AccountScreen(
                    onBack = { navController.popBackStack() },
                    versionName = com.lumi.app.BuildConfig.VERSION_NAME,
                    versionCode = com.lumi.app.BuildConfig.VERSION_CODE,
                    onOpenMemory = { navController.navigate(MEMORY_ROUTE) },
                    onOpenRobotLook = { navController.navigate(ROBOT_ROUTE) },
                    onOpenInsights = { navController.navigate(PERSONAL_INSIGHTS_ROUTE) },
                    onOpenPrivacy = { navController.navigate(PRIVACY_ROUTE) }
                )
            }
            composable(MEMORY_ROUTE) {
                com.lumi.features.home.LockScreen {
                    com.lumi.features.home.MemoryScreen(
                        onBack = { navController.popBackStack() },
                        onOpenInsights = { navController.navigate(INSIGHTS_ROUTE) }
                    )
                }
            }
            composable(PRIVACY_ROUTE) {
                com.lumi.features.home.PrivacyScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(INSIGHTS_ROUTE) {
                com.lumi.features.home.LockScreen {
                    com.lumi.features.home.InsightsScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable(CHECK_IN_ROUTE) {
                CheckInScreen(onBack = { navController.popBackStack() })
            }
            composable(Tab.CYCLE.route) {
                CycleScreen(
                    onOpenPeriod = { id -> navController.navigate("cycle/period/$id") },
                    viewModel = androidx.hilt.navigation.compose.hiltViewModel(tabOwner)
                )
            }
            composable(PERIOD_ROUTE) {
                PeriodDetailsScreen(onBack = { navController.popBackStack() })
            }
            composable(Tab.NOURISH.route) {
                com.lumi.features.nourish.NourishScreen(
                    viewModel = androidx.hilt.navigation.compose.hiltViewModel(tabOwner),
                    onOpenRecipe = { id -> navController.navigate("nourish/recipe/$id") },
                    onOpenKitchen = { navController.navigate("nourish/kitchen") },
                    onOpenShoppingList = { navController.navigate("nourish/shopping") }
                )
            }
            composable("nourish/shopping") {
                com.lumi.features.nourish.ShoppingListScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable("nourish/kitchen") {
                com.lumi.features.nourish.KitchenAssistantScreen(
                    onBack = { navController.popBackStack() },
                    onOpenRecipe = { id -> navController.navigate("nourish/recipe/$id") }
                )
            }
            composable(
                route = "nourish/recipe/{id}",
                arguments = listOf(androidx.navigation.navArgument("id") { type = androidx.navigation.NavType.StringType })
            ) { entry ->
                com.lumi.features.nourish.RecipeDetailsScreen(
                    recipeId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Tab.CARE.route) {
                com.lumi.features.care.CareScreen(
                    viewModel = androidx.hilt.navigation.compose.hiltViewModel(tabOwner),
                    onOpenSection = { section ->
                        when (section) {
                            "take-care" -> navController.navigate(TAKE_CARE_ROUTE)
                            "relax" -> navController.navigate(BREATHING_ROUTE)
                            "journal" -> navController.navigate(JOURNAL_ROUTE)
                            "comfort" -> navController.navigate(COMFORT_ROUTE)
                            "library" -> navController.navigate(LIBRARY_ROUTE)
                            "visit" -> navController.navigate(VISIT_PREP_ROUTE)
                        }
                    }
                )
            }
            composable(PERSONAL_INSIGHTS_ROUTE) {
                com.lumi.features.home.LockScreen {
                    com.lumi.features.home.PersonalInsightsScreen(
                        onBack = { navController.popBackStack() },
                        onCorrect = { navController.navigate(CHECK_IN_ROUTE) }
                    )
                }
            }
            composable(ROBOT_ROUTE) {
                com.lumi.features.lumi.RobotCustomizationScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(COMFORT_ROUTE) {
                com.lumi.features.care.ComfortKitScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(VISIT_PREP_ROUTE) {
                com.lumi.features.care.VisitPrepScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSummary = { navController.navigate(VISIT_SUMMARY_ROUTE) }
                )
            }
            composable(VISIT_SUMMARY_ROUTE) {
                com.lumi.features.care.VisitSummaryScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(JOURNAL_ROUTE) {
                com.lumi.features.home.LockScreen {
                    com.lumi.features.care.JournalScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable(BREATHING_ROUTE) {
                com.lumi.features.care.BreathingScreenHost(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TAKE_CARE_ROUTE) {
                com.lumi.features.care.TakeCareScreenHost(
                    onBack = { navController.popBackStack() },
                    onOpenChat = { navController.navigate(Tab.LUMI.route) }
                )
            }
            composable(Tab.LUMI.route) {
                LumiScreen(
                    onOpenHelp = { navController.navigate(HELP_ROUTE) },
                    viewModel = androidx.hilt.navigation.compose.hiltViewModel(tabOwner)
                )
            }
            composable(APP_LOCK_ROUTE) {
                com.lumi.features.home.AppLockSettingsScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(SETTINGS_ROUTE) {
                com.lumi.features.home.SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenRobotLook = { navController.navigate(ROBOT_ROUTE) },
                    onOpenNotifications = { navController.navigate(NOTIFICATIONS_ROUTE) },
                    onOpenPrivacy = { navController.navigate(PRIVACY_ROUTE) },
                    onOpenLibrary = { navController.navigate(LIBRARY_ROUTE) },
                    onOpenSearch = { navController.navigate(SEARCH_ROUTE) },
                    onOpenHelp = { navController.navigate(HELP_ROUTE) },
                    onOpenAppLock = { navController.navigate(APP_LOCK_ROUTE) },
                    onShareLastCrash = shareLastCrash,
                    versionName = com.lumi.app.BuildConfig.VERSION_NAME,
                    versionCode = com.lumi.app.BuildConfig.VERSION_CODE
                )
            }
            composable(CRASH_ROUTE) {
                com.lumi.features.home.CrashPreviewScreen(
                    onShare = shareCrashFile,
                    onDelete = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(NOTIFICATIONS_ROUTE) {
                com.lumi.features.lumi.NotificationSettingsScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(SEARCH_ROUTE) {
                com.lumi.features.home.SearchScreen(
                    onBack = { navController.popBackStack() },
                    onOpenRecipe = { id -> navController.navigate("nourish/recipe/$id") },
                    onOpenArticle = { id -> navController.navigate("library/$id") }
                )
            }
            composable(LIBRARY_ROUTE) {
                com.lumi.features.home.LibraryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenArticle = { id -> navController.navigate("library/$id") }
                )
            }
            composable(
                route = LIBRARY_ARTICLE_ROUTE,
                arguments = listOf(androidx.navigation.navArgument("id") { type = androidx.navigation.NavType.StringType })
            ) { entry ->
                com.lumi.features.home.LibraryArticleScreen(
                    articleId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(HELP_ROUTE) {
                com.lumi.features.home.HelpScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

/** The app's bottom navigation bar, shared by the running app and the rendered previews. */
@Composable
fun LumiNavigationBar(
    currentRoute: String?,
    onSelect: (String) -> Unit
) {
    val strings = LocalLumiStrings.current
    val tabs = Tab.entries.map { tab ->
        com.lumi.core.designsystem.component.FloatingTab(
            route = tab.route,
            icon = tab.icon,
            activeIcon = tab.activeIcon,
            iconSize = 24.dp,
            robot = tab == Tab.LUMI,
            label = when (tab) {
                Tab.HOME -> strings.tabHome
                Tab.CYCLE -> strings.tabCycle
                Tab.NOURISH -> strings.tabNourish
                Tab.CARE -> strings.tabCare
                Tab.LUMI -> strings.tabLumi
            }
        )
    }
    // Tagged so the layout test can measure where the bar starts and prove nothing is drawn
    // underneath it, on every screen, in the frame it really runs in.
    com.lumi.core.designsystem.component.LumiFloatingBar(
        tabs = tabs,
        currentRoute = currentRoute,
        onSelect = onSelect,
        modifier = androidx.compose.ui.Modifier.testTag(TAB_BAR_TAG)
    )
}
