package com.audioforge.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.audioforge.app.ui.screens.ExtractScreen
import com.audioforge.app.ui.screens.LibraryScreen
import com.audioforge.app.ui.screens.SettingsScreen
import com.audioforge.app.ui.theme.*

private enum class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    EXTRACT("extract", "Extract", Icons.Rounded.GraphicEq),
    LIBRARY("library", "Library", Icons.Rounded.LibraryMusic),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}

@Composable
fun AudioForgeNavHost(viewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        containerColor = NavyCharcoalBg,
        bottomBar = {
            NavigationBar(
                containerColor = NavyCardSurface,
                contentColor = TextPrimaryWhite
            ) {
                NavTab.entries.forEach { tab ->
                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (tab == NavTab.LIBRARY) viewModel.refreshLibrary()
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldAccent,
                            selectedTextColor = EmeraldAccent,
                            indicatorColor = EmeraldDarkContainer,
                            unselectedIconColor = TextSecondaryMuted,
                            unselectedTextColor = TextSecondaryMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavTab.EXTRACT.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavTab.EXTRACT.route) { ExtractScreen(viewModel) }
            composable(NavTab.LIBRARY.route) { LibraryScreen(viewModel) }
            composable(NavTab.SETTINGS.route) { SettingsScreen(viewModel) }
        }
    }
}