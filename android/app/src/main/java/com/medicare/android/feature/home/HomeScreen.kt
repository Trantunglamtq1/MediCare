package com.medicare.android.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.network.AppointmentDto
import com.medicare.android.core.network.HealthMetricDto
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.StatusPill
import com.medicare.android.feature.healthmetrics.MetricType
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userName: String,
    api: MedicareApiClient,
    onHealthClick: () -> Unit,
    onSearchDoctors: () -> Unit,
    onBooking: () -> Unit,
    onAppointments: () -> Unit,
    onVisits: () -> Unit,
    onResults: () -> Unit,
    onReminders: () -> Unit,
    onNotifications: () -> Unit,
    onDeposits: () -> Unit,
) {
    var nextAppointment by remember { mutableStateOf<AppointmentDto?>(null) }
    var latestMetric by remember { mutableStateOf<HealthMetricDto?>(null) }
    var unreadCount by remember { mutableIntStateOf(0) }
    var activePlansCount by remember { mutableIntStateOf(0) }
    var loadingSummary by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        if (refreshKey == 0) loadingSummary = true else refreshing = true
        coroutineScope {
            val appointmentsDef = async { runCatching { api.listAppointments() }.getOrDefault(emptyList()) }
            val metricsDef = async { runCatching { api.listHealthMetrics() }.getOrDefault(emptyList()) }
            val notificationsDef = async { runCatching { api.listNotifications() }.getOrDefault(emptyList()) }
            val plansDef = async { runCatching { api.listMedicationReminders() }.getOrDefault(emptyList()) }

            val now = System.currentTimeMillis() / 1000
            nextAppointment = appointmentsDef.await()
                .filter { it.status.lowercase() !in setOf("cancelled", "canceled", "rejected", "completed", "no_show") && it.endsAt >= now }
                .minByOrNull { it.startsAt }
            latestMetric = metricsDef.await().firstOrNull()
            unreadCount = notificationsDef.await().count { it.readAt == null }
            activePlansCount = plansDef.await().count { it.status.equals("active", ignoreCase = true) }
        }
        loadingSummary = false
        refreshing = false
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { refreshKey++ },
        modifier = Modifier.fillMaxSize().background(MedicareColors.Background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("XIN CHÀO", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted, fontWeight = FontWeight.SemiBold)
                    Text("Chào $userName", style = MaterialTheme.typography.headlineMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                    Text("Chăm sóc sức khỏe chủ động cùng MediCare.", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                }
                Box {
                    IconButton(onClick = onNotifications) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Thông báo", tint = MedicareColors.DeepInk)
                    }
                    if (unreadCount > 0) {
                        Surface(
                            color = MedicareColors.Danger,
                            shape = CircleShape,
                            modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp),
                        ) {
                            Text(
                                text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            MedicareCard(containerColor = MedicareColors.Mint) {
                Text("LỊCH HẸN TIẾP THEO", style = MaterialTheme.typography.labelSmall, color = MedicareColors.PrimaryDark, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                val appt = nextAppointment
                if (loadingSummary) {
                    Text("Đang đồng bộ lịch hẹn...", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Medium)
                    Text("Vui lòng đợi trong giây lát.", style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk.copy(alpha = 0.7f))
                } else if (appt != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = MedicareFormatters.formatTimeRange(appt.startsAt, appt.endsAt),
                            style = MaterialTheme.typography.titleMedium,
                            color = MedicareColors.DeepInk,
                            fontWeight = FontWeight.Bold,
                        )
                        StatusPill(appt.status)
                    }
                    if (!appt.reason.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(appt.reason, style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk.copy(alpha = 0.8f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onAppointments,
                        colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Xem lịch hẹn")
                    }
                } else {
                    Text("Bạn chưa có lịch khám sắp tới", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.SemiBold)
                    Text("Tìm bác sĩ chuyên khoa và chọn khung giờ phù hợp.", style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk.copy(alpha = 0.75f))
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onBooking,
                        colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Đặt lịch khám ngay")
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MedicareCard(containerColor = MedicareColors.Peach, modifier = Modifier.weight(1f).fillMaxHeight(), onClick = onHealthClick) {
                    Text("CHỈ SỐ GẦN NHẤT", style = MaterialTheme.typography.labelSmall, color = MedicareColors.DeepInk)
                    Spacer(Modifier.height(6.dp))
                    val m = latestMetric
                    if (loadingSummary) {
                        Text("...", style = MaterialTheme.typography.titleLarge, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                        Text("Đang tải", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                    } else if (m != null) {
                        val type = MetricType.fromApi(m.metricType)
                        val display = if (m.valueSecondary != null) "${m.valuePrimary}/${m.valueSecondary}" else m.valuePrimary
                        Text("$display ${m.unit}", style = MaterialTheme.typography.titleLarge, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                        Text(type.label, style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                    } else {
                        Text("Chưa có", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                        Text("Chạm để ghi nhận", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                    }
                }
                MedicareCard(containerColor = MedicareColors.Lilac, modifier = Modifier.weight(1f).fillMaxHeight(), onClick = onReminders) {
                    Text("NHẮC UỐNG THUỐC", style = MaterialTheme.typography.labelSmall, color = MedicareColors.DeepInk)
                    Spacer(Modifier.height(6.dp))
                    Text(if (loadingSummary) "..." else "$activePlansCount kế hoạch", style = MaterialTheme.typography.titleLarge, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                    Text(if (loadingSummary) "Đang tải" else "Đang hoạt động", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                }
            }
        }

        item {
            Text("TIỆN ÍCH NHANH", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted, fontWeight = FontWeight.SemiBold)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(Icons.Outlined.Search, "Tìm bác sĩ", "Theo chuyên khoa & cơ sở", onSearchDoctors)
                    QuickTile(Icons.Outlined.CalendarMonth, "Đặt lịch khám", "Chọn khung giờ trống", onBooking)
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(Icons.Outlined.Description, "Kết quả & đơn thuốc", "Bệnh án, đơn thuốc, tái khám", onResults)
                    QuickTile(Icons.Outlined.History, "Lịch sử khám", "Các lượt khám trước đây", onVisits)
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(Icons.Outlined.MonitorHeart, "Chỉ số sức khỏe", "5 loại chỉ số cá nhân", onHealthClick)
                    QuickTile(Icons.Outlined.QrCode2, "Đặt cọc & QR", "Quét VietQR & biên lai", onDeposits)
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(Icons.Outlined.Medication, "Nhắc lịch & thuốc", "Nhắc khám và uống thuốc", onReminders)
                    QuickTile(Icons.Outlined.Notifications, "Thông báo", "Cập nhật & thiết bị nhận", onNotifications)
                }
            }
        }
        }
    }
}

@Composable
private fun RowScope.QuickTile(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    MedicareCard(modifier = Modifier.weight(1f).fillMaxHeight(), onClick = onClick) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MedicareColors.MintSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MedicareColors.Primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = MedicareColors.DeepInk, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
    }
}
