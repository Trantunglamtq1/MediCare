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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.platform.LocalContext
import com.medicare.android.core.network.ApiEnvironment
import com.medicare.android.core.network.ClientIdentity
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.network.MedicareSessionStore
import com.medicare.android.feature.healthmetrics.HealthMetricsScreen
import com.medicare.android.feature.home.HomeScreen
import com.medicare.android.feature.patient.AuthScreen
import com.medicare.android.feature.patient.PatientFeature
import com.medicare.android.feature.patient.PatientFeatureScreen

private data class Destination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val destinations = listOf(
    Destination("home", "Home", Icons.Outlined.Home),
    Destination("health", "Sức khỏe", Icons.Outlined.ShowChart),
    Destination("visits", "Lịch khám", Icons.Outlined.Schedule),
    Destination("reminders", "Nhắc nhở", Icons.Outlined.FavoriteBorder),
    Destination("profile", "Hồ sơ", Icons.Outlined.PersonOutline),
)

private fun feature(route: String) = when (route) {
    "doctor-search" -> PatientFeature("TÌM KIẾM CHĂM SÓC", "Tìm bác sĩ", "Tìm theo chuyên khoa, tên bác sĩ hoặc cơ sở.", "/api/v1/doctors", false, listOf("BS. Trần Minh Anh" to "Tim mạch · Cơ sở trung tâm", "BS. Nguyễn Hoàng Nam" to "Nội tổng quát · Cơ sở phía Tây"))
    "booking" -> PatientFeature("ĐẶT LỊCH KHÁM", "Chọn thời gian khám", "Chọn bác sĩ và khung giờ phù hợp với bạn.", "/api/v1/me/appointments", false, listOf("12.12.2026 · 09:30" to "BS. Trần Minh Anh · Tim mạch", "18.12.2026 · 14:00" to "BS. Nguyễn Hoàng Nam · Tái khám"))
    "appointments" -> PatientFeature("LỊCH HẸN CỦA TÔI", "Lịch hẹn", "Xem, hủy hoặc yêu cầu đổi lịch các cuộc hẹn.", "/api/v1/me/appointments", false, listOf("12.12.2026 · 09:30" to "Đã xác nhận", "18.12.2026 · 14:00" to "Chờ xác nhận"))
    "visits" -> PatientFeature("LỊCH SỬ CHĂM SÓC", "Lịch sử khám", "Xem lại những lần khám và bác sĩ đã phụ trách.", "/api/v1/me/visits", true, listOf("08.12.2026" to "BS. Trần Minh Anh · Đã hoàn tất", "21.11.2026" to "BS. Nguyễn Hoàng Nam · Đã hoàn tất"))
    "results" -> PatientFeature("HỒ SƠ SỨC KHỎE", "Kết quả & đơn thuốc", "Đọc bệnh án đã công bố và hướng dẫn dùng thuốc.", "/api/v1/me/medical-records", true, listOf("08.12.2026" to "Khám tim mạch · Đã công bố", "Đơn thuốc #RX-20261208" to "Đang dùng"))
    "reminders" -> PatientFeature("NHẮC LỊCH", "Nhắc lịch khám", "Không bỏ lỡ lịch khám và mốc tái khám.", "/api/v1/me/appointment-reminders", true, listOf("09:00 · 12.12.2026" to "Khám tim mạch", "20:00 mỗi ngày" to "Nhắc chuẩn bị hồ sơ"))
    "medication-reminders" -> PatientFeature("QUẢN LÝ THUỐC", "Nhắc uống thuốc", "Theo dõi kế hoạch và ghi nhận từng lần uống.", "/api/v1/me/medication-reminders", true, listOf("08:00 mỗi ngày" to "Vitamin D3 · Đã ghi nhận", "20:00 mỗi ngày" to "Thuốc theo đơn · Chưa ghi nhận"))
    "notifications" -> PatientFeature("TRUNG TÂM THÔNG BÁO", "Thông báo", "Xem cập nhật và đánh dấu nội dung đã đọc.", "/api/v1/me/notifications", true, listOf("Vừa xong" to "Lịch khám của bạn đã được xác nhận", "Hôm qua" to "Đã đến giờ ghi nhận chỉ số"))
    "profile" -> PatientFeature("HỒ SƠ CÁ NHÂN", "Hồ sơ của tôi", "Quản lý thông tin cá nhân của tài khoản đang đăng nhập.", "/api/v1/me/profile", true)
    else -> PatientFeature("MEDICARE", route, "Màn hình patient đang được hoàn thiện.", "API pending", false)
}

@Composable
fun MedicareApp() {
    val context = LocalContext.current
    val sessions = remember { MedicareSessionStore(context) }
    val api = remember { MedicareApiClient(ApiEnvironment(), sessions) }
    var authenticated by remember { mutableStateOf(sessions.token() != null) }
    var identity by remember { mutableStateOf<ClientIdentity?>(null) }
    LaunchedEffect(authenticated) {
        if (authenticated) runCatching { api.currentIdentity() }.onSuccess { identity = it }.onFailure { sessions.clear(); authenticated = false }
    }
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination
    val showBottom = current?.route != "auth"
    Scaffold(bottomBar = if (showBottom) ({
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
    }) else ({}) ) { padding ->
        NavHost(navController, startDestination = if (authenticated) "home" else "auth", modifier = Modifier.padding(padding)) {
            composable("auth") { AuthScreen(api, onLogin = { identity = it; authenticated = true; navController.navigate("home") { popUpTo("auth") { inclusive = true } } }) }
            composable("home") { HomeScreen(userName = identity?.fullName ?: "bạn", onHealthClick = { navController.navigate("health") }, onSearchDoctors = { navController.navigate("doctor-search") }, onBooking = { navController.navigate("booking") }, onResults = { navController.navigate("results") }, onNotifications = { navController.navigate("notifications") }) }
            composable("health") { HealthMetricsScreen(api) }
            composable("doctor-search") { PatientFeatureScreen(feature("doctor-search"), api) }
            composable("booking") { PatientFeatureScreen(feature("booking"), api) }
            composable("appointments") { PatientFeatureScreen(feature("appointments"), api) }
            composable("visits") { PatientFeatureScreen(feature("visits"), api) }
            composable("results") { PatientFeatureScreen(feature("results"), api) }
            composable("reminders") { PatientFeatureScreen(feature("reminders"), api) }
            composable("medication-reminders") { PatientFeatureScreen(feature("medication-reminders"), api) }
            composable("notifications") { PatientFeatureScreen(feature("notifications"), api) }
            composable("profile") { PatientFeatureScreen(feature("profile"), api) }
        }
    }
}
