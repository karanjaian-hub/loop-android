package com.iankaranja.loop

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.iankaranja.loop.onboarding.AppLockPrefs
import com.iankaranja.loop.onboarding.OnboardingPrefs
import com.iankaranja.loop.onboarding.PermissionOnboardingScreen
import com.iankaranja.loop.ui.add.AddItemScreen
import com.iankaranja.loop.ui.history.HistoryScreen
import com.iankaranja.loop.ui.settings.BiometricLockScreen
import com.iankaranja.loop.ui.settings.SettingsScreen
import com.iankaranja.loop.ui.stats.StatsScreen
import com.iankaranja.loop.ui.theme.LoopTheme
import com.iankaranja.loop.ui.today.TodayScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private object Routes {
    const val TODAY = "today"
    const val ADD = "add"
    const val STATS = "stats"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

// Only the four real destinations sit in the bottom bar -- Add is an
// action, not a place, so it moves to a FAB on Today instead of
// competing for space as a fifth tab.
private data class NavItem(val route: String, val label: String, val icon: ImageVector)

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var onboardingPrefs: OnboardingPrefs
    @Inject lateinit var appLockPrefs: AppLockPrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            LoopTheme {
                var onboardingComplete by remember {
                    mutableStateOf(onboardingPrefs.hasCompletedOnboarding)
                }
                var isUnlocked by remember {
                    mutableStateOf(!appLockPrefs.isAppLockEnabled)
                }

                when {
                    !onboardingComplete -> PermissionOnboardingScreen(
                        onComplete = {
                            onboardingPrefs.hasCompletedOnboarding = true
                            onboardingComplete = true
                        }
                    )
                    !isUnlocked -> BiometricLockScreen(
                        activity = this,
                        onUnlocked = { isUnlocked = true }
                    )
                    else -> LoopNavHost(appLockPrefs = appLockPrefs)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoopNavHost(appLockPrefs: AppLockPrefs) {
    val navController = rememberNavController()
    val destinations = listOf(
        NavItem(Routes.TODAY, "Today", Icons.Filled.CheckCircle),
        NavItem(Routes.STATS, "Stats", Icons.Filled.BarChart),
        NavItem(Routes.HISTORY, "History", Icons.Filled.History),
        NavItem(Routes.SETTINGS, "Settings", Icons.Filled.Settings)
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(titleFor(currentRoute)) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors()
            )
        },
        floatingActionButton = {
            // FAB only makes sense on Today -- elsewhere it would float
            // over content with no clear action, so it's conditional
            // rather than global chrome.
            if (currentRoute == Routes.TODAY) {
                FloatingActionButton(onClick = { navController.navigate(Routes.ADD) }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add item")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                destinations.forEach { item ->
                    NavigationBarItem(
                        selected = backStackEntry?.destination?.hierarchy?.any { it.route == item.route } == true,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TODAY,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.TODAY) {
                TodayScreen(onAddClick = { navController.navigate(Routes.ADD) })
            }
            composable(Routes.ADD) {
                AddItemScreen(onSaved = { navController.popBackStack() })
            }
            composable(Routes.STATS) {
                StatsScreen()
            }
            composable(Routes.HISTORY) {
                HistoryScreen()
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(appLockPrefs = appLockPrefs)
            }
        }
    }
}

// Add has no tab of its own, so it needs an explicit title here too --
// otherwise the top bar would show a blank string while that screen is open.
private fun titleFor(route: String?): String = when (route) {
    Routes.TODAY -> "Loop"
    Routes.ADD -> "Add item"
    Routes.STATS -> "Stats"
    Routes.HISTORY -> "History"
    Routes.SETTINGS -> "Settings"
    else -> "Loop"
}
