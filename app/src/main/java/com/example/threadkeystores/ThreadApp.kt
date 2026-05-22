package com.example.threadkeystores

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.threadkeystores.data.ThemeMode
import com.example.threadkeystores.ui.add.AddCredentialScreen
import com.example.threadkeystores.ui.detail.CredentialDetailScreen
import com.example.threadkeystores.ui.discovery.DiscoveryScreen
import com.example.threadkeystores.ui.home.HomeScreen
import com.example.threadkeystores.ui.menu.AppLogsScreen
import com.example.threadkeystores.ui.menu.ClearPreferredCredentialsScreen
import com.example.threadkeystores.ui.menu.MenuScreen

sealed class Screen(val route: String, val label: String) {
    data object Home : Screen("home", "Credentials")
    data object Discovery : Screen("discovery", "Discovery")
    data object MenuTab : Screen("menu", "Menu")
    data object MenuClearPreferred : Screen("menu/clear-preferred", "Clear Preferred Credentials")
    data object MenuLogs : Screen("menu/logs", "App Logs")
    data object Add : Screen(
        "add?borderAgentId={borderAgentId}&networkName={networkName}",
        "Add Credential"
    ) {
        fun createRoute(borderAgentId: String? = null, networkName: String? = null): String {
            val params = mutableListOf<String>()
            if (borderAgentId != null) params += "borderAgentId=$borderAgentId"
            if (!networkName.isNullOrEmpty()) {
                params += "networkName=${Uri.encode(networkName)}"
            }
            return if (params.isEmpty()) "add" else "add?" + params.joinToString("&")
        }
    }
    data object Detail : Screen("detail/{index}", "Credential Detail") {
        fun createRoute(index: Int): String = "detail/$index"
    }
    data object PreferredDetail : Screen("detail/preferred", "Preferred Credential")
}

val bottomNavItems = listOf(Screen.Home, Screen.Discovery, Screen.MenuTab)

@Composable
fun ThreadApp(
    activity: MainActivity,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { screen ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                when (screen) {
                                    Screen.Home -> Icons.Default.Home
                                    Screen.Discovery -> Icons.Default.Search
                                    Screen.MenuTab -> Icons.Default.Menu
                                    else -> Icons.Default.Home
                                },
                                contentDescription = screen.label
                            )
                        },
                        label = { Text(screen.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    activity = activity,
                    snackbarHostState = snackbarHostState,
                    onNavigateToAdd = { navController.navigate(Screen.Add.createRoute()) },
                    onNavigateToDetail = { index ->
                        navController.navigate(Screen.Detail.createRoute(index))
                    },
                    onNavigateToPreferredDetail = {
                        navController.navigate(Screen.PreferredDetail.route)
                    }
                )
            }
            composable(Screen.PreferredDetail.route) {
                CredentialDetailScreen(
                    activity = activity,
                    credentialIndex = 0,
                    isPreferredView = true,
                    snackbarHostState = snackbarHostState,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.Detail.route,
                arguments = listOf(navArgument("index") { type = NavType.IntType })
            ) { backStackEntry ->
                val index = backStackEntry.arguments?.getInt("index") ?: 0
                CredentialDetailScreen(
                    activity = activity,
                    credentialIndex = index,
                    snackbarHostState = snackbarHostState,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.Add.route,
                arguments = listOf(
                    navArgument("borderAgentId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("networkName") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val borderAgentId = backStackEntry.arguments?.getString("borderAgentId")
                val networkName = backStackEntry.arguments?.getString("networkName")
                    ?.let { Uri.decode(it) }
                AddCredentialScreen(
                    activity = activity,
                    snackbarHostState = snackbarHostState,
                    prefillBorderAgentId = borderAgentId,
                    prefillNetworkName = networkName,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Discovery.route) {
                DiscoveryScreen(
                    activity = activity,
                    snackbarHostState = snackbarHostState,
                    onPrefillAdd = { baidHex, networkName ->
                        navController.navigate(
                            Screen.Add.createRoute(
                                borderAgentId = baidHex,
                                networkName = networkName,
                            )
                        )
                    },
                )
            }
            composable(Screen.MenuTab.route) {
                MenuScreen(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    onNavigateToClearPreferred = {
                        navController.navigate(Screen.MenuClearPreferred.route)
                    },
                    onNavigateToLogs = {
                        navController.navigate(Screen.MenuLogs.route)
                    }
                )
            }
            composable(Screen.MenuClearPreferred.route) {
                ClearPreferredCredentialsScreen(
                    snackbarHostState = snackbarHostState,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Screen.MenuLogs.route) {
                AppLogsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
