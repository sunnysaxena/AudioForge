package com.audioforge.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.audioforge.app.ui.theme.TextSecondaryMuted

enum class NavTab(val route: String, val label: String, val icon: ImageVector) {
    Extract("extract", "Extract", Icons.Rounded.Download),
    Library("library", "Library", Icons.Rounded.LibraryMusic),
    Settings("settings", "Settings", Icons.Rounded.Settings)
}

@Composable
fun AudioForgeNavApp(viewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavTab.Extract.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = NavyCardSurface) {
                NavTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (tab == NavTab.Library) viewModel.refreshLibrary()
                            navController.navigate(tab.route) {
                                popUpTo(NavTab.Extract.route) { saveState = true }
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
            startDestination = NavTab.Extract.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavTab.Extract.route) { ExtractScreen(viewModel) }
            composable(NavTab.Library.route) { LibraryScreen(viewModel) }
            composable(NavTab.Settings.route) { SettingsScreen(viewModel) }
        }
    }
}