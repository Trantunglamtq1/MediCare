package com.medicare.android.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.network.PatientProfileDto
import com.medicare.android.core.ui.DatePickerField
import com.medicare.android.core.ui.ErrorState
import com.medicare.android.core.ui.InfoRow
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.MessageBanner
import com.medicare.android.core.ui.ScreenHeader
import com.medicare.android.core.ui.SectionDivider
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    api: MedicareApiClient,
    onOpenNotifications: () -> Unit,
    onOpenResults: () -> Unit,
    onOpenVisits: () -> Unit,
    onOpenDeposits: () -> Unit,
    onProfileUpdated: (PatientProfileDto) -> Unit = {},
    onLogout: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<PatientProfileDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var banner by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var showEdit by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        runCatching { api.getProfile() }
            .onSuccess { profile = it }
            .onFailure { error = it.message ?: "Không thể tải hồ sơ cá nhân." }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "HỒ SƠ CÁ NHÂN",
            title = "Hồ sơ của tôi",
            subtitle = "Thông tin cá nhân gắn với tài khoản đang đăng nhập.",
            onRefresh = { refreshKey++ },
        )

        MessageBanner(banner, isError = false)

        when {
            loading -> LoadingState("Đang tải hồ sơ cá nhân...")
            error != null -> ErrorState(error!!) { refreshKey++ }
            profile != null -> {
                val p = profile!!
                LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
                    item {
                        MedicareCard(containerColor = MedicareColors.Mint) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(56.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        p.fullName.split(" ").takeLast(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString(""),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MedicareColors.PrimaryDark,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(p.fullName, style = MaterialTheme.typography.titleLarge, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                                    Text(p.email, style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk.copy(alpha = 0.8f))
                                    Text("Mã bệnh nhân: ${p.patientCode}", style = MaterialTheme.typography.labelSmall, color = MedicareColors.PrimaryDark, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    item {
                        MedicareCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Thông tin cá nhân", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                                TextButton(onClick = { showEdit = true }) { Text("Chỉnh sửa") }
                            }
                            SectionDivider()
                            InfoRow("Họ và tên", p.fullName)
                            InfoRow("Ngày sinh", MedicareFormatters.formatIsoDate(p.birthDate))
                            InfoRow("Giới tính", MedicareFormatters.sexLabel(p.sex))
                            InfoRow("Số điện thoại", p.phone)
                            InfoRow("Địa chỉ", p.address)
                        }
                    }

                    item {
                        MedicareCard {
                            Text("Hồ sơ & Cài đặt", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = onOpenResults, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                                Text("Bệnh án, đơn thuốc & tái khám")
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onOpenVisits, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                                Text("Lịch sử khám bệnh")
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onOpenDeposits, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                                Text("Đặt cọc & thanh toán QR")
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onOpenNotifications, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                                Text("Trung tâm thông báo & Thiết bị")
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { showLogoutConfirm = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MedicareColors.Danger),
                        ) {
                            Text("Đăng xuất")
                        }
                    }
                }
            }
        }
    }

    if (showEdit && profile != null) {
        EditProfileDialog(
            profile = profile!!,
            onDismiss = { showEdit = false },
            onSave = { fullName, birthDate, sex, phone, address ->
                val updated = api.updateProfile(fullName, birthDate, sex, phone, address)
                profile = updated
                onProfileUpdated(updated)
                showEdit = false
                banner = "Đã cập nhật hồ sơ cá nhân."
            },
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Đăng xuất khỏi MediCare?") },
            text = { Text("Phiên đăng nhập hiện tại sẽ được đóng an toàn.") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        scope.launch {
                            runCatching { api.logout() }
                            onLogout()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.Danger),
                ) { Text("Đăng xuất") }
            },
            dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("Huỷ") } },
        )
    }
}

@Composable
private fun EditProfileDialog(
    profile: PatientProfileDto,
    onDismiss: () -> Unit,
    onSave: suspend (String, String?, String?, String?, String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var fullName by remember(profile) { mutableStateOf(profile.fullName) }
    var birthDate by remember(profile) { mutableStateOf(profile.birthDate ?: "") }
    var sex by remember(profile) { mutableStateOf(profile.sex ?: "") }
    var phone by remember(profile) { mutableStateOf(profile.phone ?: "") }
    var address by remember(profile) { mutableStateOf(profile.address ?: "") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chỉnh sửa hồ sơ", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MessageBanner(error, isError = true)
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Họ và tên") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DatePickerField(
                    label = "Ngày sinh",
                    isoDate = birthDate,
                    onDateSelected = { birthDate = it },
                    allowClear = true,
                    maxDateUtcMillis = System.currentTimeMillis(),
                )
                Text("Giới tính", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("male" to "Nam", "female" to "Nữ", "other" to "Khác", "unknown" to "Chưa xác định")) { (code, label) ->
                        FilterChip(selected = sex.equals(code, ignoreCase = true), onClick = { sex = code }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Số điện thoại") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Địa chỉ") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = !saving,
                onClick = {
                    if (fullName.isBlank()) {
                        error = "Họ và tên không được để trống."
                        return@Button
                    }
                    scope.launch {
                        saving = true
                        error = null
                        runCatching { onSave(fullName, birthDate.ifBlank { null }, sex.ifBlank { null }, phone.ifBlank { null }, address.ifBlank { null }) }
                            .onFailure { error = it.message ?: "Không thể cập nhật hồ sơ." }
                        saving = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
            ) { Text(if (saving) "Đang lưu..." else "Lưu thay đổi") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
    )
}
