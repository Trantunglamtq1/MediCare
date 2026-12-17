package com.medicare.android.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.medicare.android.core.network.ApiEnvironment
import com.medicare.android.core.network.ClientIdentity
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.network.MedicareSessionStore
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.feature.appointments.AppointmentsScreen
import com.medicare.android.feature.auth.AuthScreen
import com.medicare.android.feature.auth.NonPatientRoleScreen
import com.medicare.android.feature.booking.BookingScreen
import com.medicare.android.feature.deposits.DepositsScreen
import com.medicare.android.feature.discovery.DoctorDiscoveryScreen
import com.medicare.android.feature.healthmetrics.HealthMetricsScreen
import com.medicare.android.feature.home.HomeScreen
import com.medicare.android.feature.notifications.NotificationsScreen
import com.medicare.android.feature.profile.ProfileScreen
import com.medicare.android.feature.reminders.RemindersScreen
import com.medicare.android.feature.results.MedicalResultsScreen
import com.medicare.android.feature.visits.VisitsScreen
import kotlinx.coroutines.launch

private data class Destination(val route: String, val label: String, val icon: ImageVector)

private val bottomDestinations = listOf(
    Destination("home", "Trang chủ", Icons.Outlined.Home),
    Destination("health", "Sức khỏe", Icons.Outlined.MonitorHeart),
    Destination("appointments", "Lịch hẹn", Icons.Outlined.CalendarMonth),
    Destination("reminders", "Nhắc nhở", Icons.Outlined.Medication),
    Destination("profile", "Hồ sơ", Icons.Outlined.PersonOutline),
)

@Composable
fun MedicareApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessions = remember { MedicareSessionStore(context) }
    var authenticated by remember { mutableStateOf(sessions.token() != null) }
    var identity by remember { mutableStateOf<ClientIdentity?>(null) }
    var checkingSession by remember { mutableStateOf(sessions.token() != null) }
    val api = remember {
        MedicareApiClient(
            environment = ApiEnvironment(),
            sessions = sessions,
            onUnauthorized = {
                scope.launch {
                    identity = null
                    authenticated = false
                    checkingSession = false
                }
            },
        )
    }

    LaunchedEffect(authenticated) {
        if (authenticated && identity == null) {
            checkingSession = true
            runCatching { api.currentIdentity() }
                .onSuccess { identity = it }
                .onFailure {
                    sessions.clear()
                    identity = null
                    authenticated = false
                }
            checkingSession = false
        } else if (!authenticated) {
            identity = null
            checkingSession = false
        }
    }

    if (checkingSession) {
        LoadingState("Đang khôi phục phiên đăng nhập...")
        return
    }

    if (!authenticated || identity == null) {
        AuthScreen(api = api, onLogin = { loggedIn ->
            identity = loggedIn
            authenticated = true
        })
        return
    }

    val currentIdentity = identity!!
    if (!currentIdentity.isPatientOnly) {
        NonPatientRoleScreen(identity = currentIdentity, onLogout = {
            scope.launch {
                runCatching { api.logout() }
                sessions.clear()
                identity = null
                authenticated = false
            }
        })
        return
    }

    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination
    val topRoutes = remember { bottomDestinations.map { it.route }.toSet() }
    val showBottom = current?.route in topRoutes
    val navigateToTopTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottom) {
                NavigationBar(containerColor = Color.White) {
                    bottomDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = current?.hierarchy?.any { it.route == destination.route } == true,
                            onClick = { navigateToTopTab(destination.route) },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding),
        ) {
            composable("home") {
                HomeScreen(
                    userName = currentIdentity.fullName,
                    api = api,
                    onHealthClick = { navigateToTopTab("health") },
                    onSearchDoctors = { navController.navigate("doctor-search") },
                    onBooking = { navController.navigate("booking") },
                    onAppointments = { navigateToTopTab("appointments") },
                    onVisits = { navController.navigate("visits") },
                    onResults = { navController.navigate("results") },
                    onReminders = { navigateToTopTab("reminders") },
                    onNotifications = { navController.navigate("notifications") },
                    onDeposits = { navController.navigate("deposits") },
                )
            }
            composable("health") {
                HealthMetricsScreen(api = api)
            }
            composable("appointments") {
                AppointmentsScreen(
                    api = api,
                    onBookNew = { navController.navigate("booking") },
                    onOpenVisits = { navController.navigate("visits") },
                )
            }
            composable("reminders") {
                RemindersScreen(api = api, initialTab = 0)
            }
            composable("medication-reminders") {
                RemindersScreen(api = api, initialTab = 1)
            }
            composable("profile") {
                ProfileScreen(
                    api = api,
                    onOpenNotifications = { navController.navigate("notifications") },
                    onOpenResults = { navController.navigate("results") },
                    onOpenVisits = { navController.navigate("visits") },
                    onOpenDeposits = { navController.navigate("deposits") },
                    onProfileUpdated = { updated ->
                        identity = identity?.copy(fullName = updated.fullName)
                    },
                    onLogout = {
                        sessions.clear()
                        identity = null
                        authenticated = false
                    },
                )
            }
            composable("doctor-search") {
                DoctorDiscoveryScreen(
                    api = api,
                    onBack = { navController.popBackStack() },
                    onBookDoctor = { doctorId -> navController.navigate("booking?doctorId=$doctorId") },
                )
            }
            composable(
                route = "booking?doctorId={doctorId}",
                arguments = listOf(navArgument("doctorId") { type = NavType.LongType; defaultValue = -1L }),
            ) { backStack ->
                val doctorId = backStack.arguments?.getLong("doctorId")?.takeIf { it > 0L }
                BookingScreen(
                    api = api,
                    initialDoctorId = doctorId,
                    onBack = { navController.popBackStack() },
                    onBooked = {
                        navController.navigate("appointments") {
                            popUpTo("home") { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable("visits") {
                VisitsScreen(
                    api = api,
                    onBack = { navController.popBackStack() },
                    onOpenResults = { navController.navigate("results") },
                )
            }
            composable("results") {
                MedicalResultsScreen(
                    api = api,
                    onBack = { navController.popBackStack() },
                    onOpenBooking = { doctorId ->
                        if (doctorId != null) navController.navigate("booking?doctorId=$doctorId")
                        else navController.navigate("booking")
                    },
                    onOpenMedicationReminders = { navController.navigate("medication-reminders") },
                )
            }
            composable("notifications") {
                NotificationsScreen(
                    api = api,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("deposits") {
                DepositsScreen(
                    api = api,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
