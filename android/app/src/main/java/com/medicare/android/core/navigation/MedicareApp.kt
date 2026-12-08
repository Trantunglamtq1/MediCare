package com.medicare.android.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.medicare.android.feature.healthmetrics.HealthMetricsScreen
import com.medicare.android.feature.home.HomeScreen
import com.medicare.android.feature.home.PlaceholderScreen

private data class Destination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val destinations = listOf(
    Destination("home", "Home", Icons.Outlined.Home),
    Destination("health", "Sức khỏe", Icons.Outlined.ShowChart),
    Destination("visits", "Lịch khám", Icons.Outlined.Schedule),
    Destination("reminders", "Nhắc nhở", Icons.Outlined.FavoriteBorder),
    Destination("profile", "Hồ sơ", Icons.Outlined.PersonOutline),
)

@Composable
fun MedicareApp() {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination
    Scaffold(bottomBar = {
        NavigationBar {
            destinations.forEach { destination ->
                NavigationBarItem(
                    selected = current?.hierarchy?.any { it.route == destination.route } == true,
                    onClick = { navController.navigate(destination.route) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                    icon = { Icon(destination.icon, contentDescription = destination.label) },
                    label = { Text(destination.label) },
                )
            }
        }
    }) { padding ->
        NavHost(navController, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") { HomeScreen(onHealthClick = { navController.navigate("health") }) }
            composable("health") { HealthMetricsScreen() }
            composable("visits") { PlaceholderScreen("Lịch khám") }
            composable("reminders") { PlaceholderScreen("Nhắc nhở") }
            composable("profile") { PlaceholderScreen("Hồ sơ của tôi") }
        }
    }
}
