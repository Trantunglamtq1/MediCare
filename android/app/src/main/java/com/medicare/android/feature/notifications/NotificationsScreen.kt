package com.medicare.android.feature.notifications

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.network.NotificationDeviceDto
import com.medicare.android.core.network.NotificationDto
import com.medicare.android.core.network.NotificationPreferencesDto
import com.medicare.android.core.ui.EmptyState
import com.medicare.android.core.ui.ErrorState
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.MessageBanner
import com.medicare.android.core.ui.ScreenHeader
import com.medicare.android.core.ui.StatusPill
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private class LocalDeviceCache(context: Context) {
    private val prefs = context.getSharedPreferences("medicare_registered_devices", Context.MODE_PRIVATE)

    fun load(): List<NotificationDeviceDto> {
        val raw = prefs.getString("items", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                NotificationDeviceDto(
                    id = obj.optLong("id"),
                    platform = obj.optString("platform", "android"),
                    active = obj.optBoolean("active", true),
                    createdAt = obj.optLong("createdAt"),
                    lastSeenAt = obj.optLong("lastSeenAt"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(items: List<NotificationDeviceDto>) {
        val arr = JSONArray().apply {
            items.forEach { d ->
                put(
                    JSONObject()
                        .put("id", d.id)
                        .put("platform", d.platform)
                        .put("active", d.active)
                        .put("createdAt", d.createdAt)
                        .put("lastSeenAt", d.lastSeenAt),
                )
            }
        }
        prefs.edit { putString("items", arr.toString()) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(api: MedicareApiClient, onBack: () -> Unit) {
    val context = LocalContext.current
    val deviceCache = remember(context) { LocalDeviceCache(context) }
    val scope = rememberCoroutineScope()
    var tabIndex by remember { mutableIntStateOf(0) }
    var notifications by remember { mutableStateOf<List<NotificationDto>>(emptyList()) }
    var preferences by remember { mutableStateOf<NotificationPreferencesDto?>(null) }
    var registeredDevices by remember { mutableStateOf(deviceCache.load()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var banner by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        runCatching {
            coroutineScope {
                val n = async { api.listNotifications() }
                val p = async { api.getNotificationPreferences() }
                notifications = n.await()
                preferences = p.await()
            }
        }.onFailure { error = it.message ?: "Không thể tải trung tâm thông báo." }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "TRUNG TÂM THÔNG BÁO",
            title = "Thông báo",
            subtitle = "Theo dõi cập nhật lịch khám và tuỳ chỉnh kênh nhận thông báo.",
            onBack = onBack,
            onRefresh = { refreshKey++ },
        )

        TabRow(selectedTabIndex = tabIndex, containerColor = MedicareColors.Background) {
            val unread = notifications.count { it.readAt == null }
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Hộp thư ($unread mới)") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Kênh & Thiết bị") })
        }
        Spacer(Modifier.height(12.dp))
        MessageBanner(banner, isError = false)
        MessageBanner(actionError, isError = true)

        when {
            loading -> LoadingState("Đang tải thông báo...")
            error != null -> ErrorState(error!!) { refreshKey++ }
            tabIndex == 0 -> {
                if (notifications.isEmpty()) {
                    EmptyState("Chưa có thông báo mới", "Các nhắc lịch khám, tái khám và nhắc uống thuốc sẽ xuất hiện tại đây.")
                } else {
                    PullToRefreshBox(
                        isRefreshing = loading,
                        onRefresh = { refreshKey++ },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(notifications, key = { it.id }) { item ->
                                val isRead = item.readAt != null
                                MedicareCard(containerColor = if (isRead) androidx.compose.ui.graphics.Color.White else MedicareColors.MintSoft) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(MedicareFormatters.notificationKindLabel(item.kind), style = MaterialTheme.typography.labelSmall, color = MedicareColors.Primary, fontWeight = FontWeight.SemiBold)
                                        StatusPill(if (isRead) "read" else "unread")
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.body, style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk.copy(alpha = 0.85f))
                                    Spacer(Modifier.height(8.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "${MedicareFormatters.notificationChannelLabel(item.channel)} · ${MedicareFormatters.formatDateTime(item.sentAt ?: item.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MedicareColors.Muted,
                                        )
                                        if (!isRead) {
                                            OutlinedButton(onClick = {
                                                scope.launch {
                                                    actionError = null
                                                    runCatching { api.markNotificationRead(item.id) }
                                                        .onSuccess { banner = "Đã đánh dấu đã đọc."; refreshKey++ }
                                                        .onFailure { actionError = it.message ?: "Không thể cập nhật thông báo." }
                                                }
                                            }) {
                                                Text("Đã đọc")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> NotificationSettingsTab(
                preferences = preferences,
                registeredDevices = registeredDevices,
                onSavePrefs = { inApp, push, email, sms ->
                    scope.launch {
                        actionError = null
                        runCatching { api.updateNotificationPreferences(inApp, push, email, sms) }
                            .onSuccess { preferences = it; banner = "Đã lưu cài đặt kênh thông báo." }
                            .onFailure { actionError = it.message ?: "Không thể lưu cài đặt kênh thông báo." }
                    }
                },
                onRegisterDevice = { token ->
                    scope.launch {
                        actionError = null
                        runCatching { api.registerDevice("android", token) }
                            .onSuccess { device ->
                                val updated = (registeredDevices.filterNot { it.id == device.id } + device)
                                registeredDevices = updated
                                deviceCache.save(updated)
                                banner = "Đã đăng ký thiết bị Android nhận thông báo."
                            }
                            .onFailure { actionError = it.message ?: "Không thể đăng ký thiết bị." }
                    }
                },
                onRevokeDevice = { deviceId ->
                    scope.launch {
                        actionError = null
                        runCatching { api.revokeDevice(deviceId) }
                            .onSuccess {
                                val updated = registeredDevices.filterNot { it.id == deviceId }
                                registeredDevices = updated
                                deviceCache.save(updated)
                                banner = "Đã gỡ thiết bị nhận thông báo."
                            }
                            .onFailure { actionError = it.message ?: "Không thể gỡ thiết bị." }
                    }
                },
            )
        }
    }
}

@Composable
private fun NotificationSettingsTab(
    preferences: NotificationPreferencesDto?,
    registeredDevices: List<NotificationDeviceDto>,
    onSavePrefs: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onRegisterDevice: (String) -> Unit,
    onRevokeDevice: (Long) -> Unit,
) {
    var inApp by remember(preferences) { mutableStateOf(preferences?.inAppEnabled ?: true) }
    var push by remember(preferences) { mutableStateOf(preferences?.pushEnabled ?: false) }
    var email by remember(preferences) { mutableStateOf(preferences?.emailEnabled ?: false) }
    var sms by remember(preferences) { mutableStateOf(preferences?.smsEnabled ?: false) }
    var deviceToken by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            MedicareCard {
                Text("Kênh nhận thông báo", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                PreferenceToggle("Trong ứng dụng", "Hiển thị trong mục Thông báo của MediCare", inApp) { inApp = it }
                PreferenceToggle("Thông báo đẩy", "Cần đăng ký thiết bị trước khi bật", push) { push = it }
                PreferenceToggle("Email", "Gửi thông báo qua địa chỉ email tài khoản", email) { email = it }
                PreferenceToggle("Tin nhắn SMS", "Nhận nhắc nhở qua tin nhắn điện thoại", sms) { sms = it }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSavePrefs(inApp, push, email, sms) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                ) {
                    Text("Lưu tuỳ chọn thông báo")
                }
            }
        }

        item {
            MedicareCard {
                Text("Thiết bị nhận thông báo", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Đăng ký mã thiết bị Android để nhận thông báo đẩy từ hệ thống.", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = deviceToken,
                    onValueChange = { deviceToken = it },
                    label = { Text("Mã định danh thiết bị (Push token)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    enabled = deviceToken.isNotBlank(),
                    onClick = { onRegisterDevice(deviceToken); deviceToken = "" },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.Primary),
                ) {
                    Text("Đăng ký thiết bị này")
                }

                if (registeredDevices.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    registeredDevices.forEach { dev ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Thiết bị Android #${dev.id}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Đăng ký: ${MedicareFormatters.formatDateTime(dev.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                            }
                            OutlinedButton(
                                onClick = { onRevokeDevice(dev.id) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MedicareColors.Danger),
                            ) {
                                Text("Gỡ")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceToggle(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
