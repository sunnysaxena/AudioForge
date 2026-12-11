package com.audioforge.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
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
import com.audioforge.app.ui.theme.EmeraldAccent
import com.audioforge.app.ui.theme.EmeraldDarkContainer
import com.audioforge.app.ui.theme.NavyCardSurface
import com.audioforge.app.ui.theme.NavyCharcoalBg
import com.audioforge.app.ui.theme.TextPrimaryWhite
import com.audioforge.app.ui.theme.TextSecondaryMuted

private enum class ForgeRoute(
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
    val selectedTabIndex by viewModel.selectedTabIndex.collectAsState()
    androidx.compose.runtime.LaunchedEffect(selectedTabIndex) {
        val targetRoute = ForgeRoute.entries.getOrNull(selectedTabIndex)?.route ?: return@LaunchedEffect
        if (currentDestination?.route != targetRoute) {
            navController.navigate(targetRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        containerColor = NavyCharcoalBg,
        bottomBar = {
            NavigationBar(
                containerColor = NavyCardSurface,
                contentColor = TextPrimaryWhite
            ) {
                ForgeRoute.entries.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            viewModel.selectTab(ForgeRoute.entries.indexOf(item))
                            if (item == ForgeRoute.LIBRARY) viewModel.refreshLibrary()
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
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
            startDestination = ForgeRoute.EXTRACT.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(ForgeRoute.EXTRACT.route) { ExtractScreen(viewModel) }
            composable(ForgeRoute.LIBRARY.route) { LibraryScreen(viewModel) }
            composable(ForgeRoute.SETTINGS.route) { SettingsScreen(viewModel) }
        }
    }
}