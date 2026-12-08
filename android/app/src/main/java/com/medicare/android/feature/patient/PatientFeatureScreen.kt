package com.medicare.android.feature.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.medicare.android.core.network.ApiException
import com.medicare.android.core.network.ClientIdentity
import com.medicare.android.core.network.MedicareApiClient
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

data class PatientFeature(
    val eyebrow: String,
    val title: String,
    val description: String,
    val api: String,
    val available: Boolean,
    val rows: List<Pair<String, String>> = emptyList(),
)

@Composable
fun PatientFeatureScreen(feature: PatientFeature, api: MedicareApiClient, onPrimary: () -> Unit = {}) {
    var rows by remember(feature.api) { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var loading by remember(feature.api) { mutableStateOf(true) }
    var error by remember(feature.api) { mutableStateOf<String?>(null) }
    var retryKey by remember { mutableStateOf(0) }
    var showActions by remember(feature.api) { mutableStateOf(false) }
    var actionMessage by remember(feature.api) { mutableStateOf<String?>(null) }
    var actionError by remember(feature.api) { mutableStateOf<String?>(null) }
    LaunchedEffect(feature.api, retryKey) {
        loading = true
        error = null
        runCatching { api.getRows(feature.api) }.onSuccess { rows = it }.onFailure { error = it.message ?: "Không thể tải dữ liệu" }
        loading = false
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFF7F9F7)).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text(feature.eyebrow, style = MaterialTheme.typography.labelSmall, color = Color(0xFF77918A))
        Text(feature.title, style = MaterialTheme.typography.headlineLarge, color = Color(0xFF23443C))
        Text(feature.description, color = Color(0xFF788782))
        Spacer(Modifier.height(16.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF6F0)), shape = RoundedCornerShape(12.dp)) { Row(Modifier.fillMaxWidth().padding(14.dp)) { Text("●", color = Color(0xFF237D6C)); Column(Modifier.padding(start = 10.dp)) { Text("Đang đọc dữ liệu từ backend", style = MaterialTheme.typography.labelLarge, color = Color(0xFF31584E)); Text(feature.api, style = MaterialTheme.typography.bodySmall, color = Color(0xFF8B9B95)) } } }
        Spacer(Modifier.height(18.dp))
        Button(onClick = { showActions = !showActions; actionError = null; actionMessage = null }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF145D50))) { Text(if (showActions) "Đóng thao tác" else "+  Thực hiện thao tác") }
        if (showActions) PatientActionPanel(feature, api, onSaved = { actionMessage = it; actionError = null; retryKey++ }, onError = { actionError = it; actionMessage = null })
        actionMessage?.let { Text(it, color = Color(0xFF237D6C), modifier = Modifier.padding(top = 10.dp)) }
        actionError?.let { Text(it, color = Color(0xFF9C3B2F), modifier = Modifier.padding(top = 10.dp)) }
        Spacer(Modifier.height(20.dp))
        when {
            loading -> CircularProgressIndicator(color = Color(0xFF145D50))
            error != null -> Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EC)), shape = RoundedCornerShape(14.dp)) { Column(Modifier.padding(18.dp)) { Text("Không thể tải dữ liệu", style = MaterialTheme.typography.titleMedium); Text(error!!); Spacer(Modifier.height(10.dp)); Button(onClick = { retryKey++ }) { Text("Thử lại") } } }
            rows.isEmpty() -> Text("Backend chưa trả dữ liệu cho tài khoản hiện tại.", color = Color(0xFF788782))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(rows) { row -> Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) { Column(Modifier.fillMaxWidth().padding(17.dp)) { row.entries.take(6).forEach { (key, value) -> Text("$key: $value", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF31554B)) } } } } }
        }
    }
}

@Composable
private fun PatientActionPanel(feature: PatientFeature, api: MedicareApiClient, onSaved: (String) -> Unit, onError: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var id by remember { mutableStateOf("") }
    var version by remember { mutableStateOf("0") }
    var shiftId by remember { mutableStateOf("") }
    var startsAt by remember { mutableStateOf("") }
    var endsAt by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var medicationId by remember { mutableStateOf("") }
    var doseText by remember { mutableStateOf("") }
    var startsOn by remember { mutableStateOf(LocalDate.now().toString()) }
    var localTime by remember { mutableStateOf("08:00") }
    var timezone by remember { mutableStateOf("Asia/Ho_Chi_Minh") }
    var leadMinutes by remember { mutableStateOf("60") }

    fun submit(work: suspend () -> Unit, success: String) {
        scope.launch { loading = true; onError(""); runCatching { work() }.onSuccess { onSaved(success) }.onFailure { onError(it.message ?: "Không thể hoàn tất thao tác.") }; loading = false }
    }
    fun epoch(value: String) = runCatching { LocalDateTime.parse(value).toEpochSecond(ZoneOffset.UTC) }.getOrDefault(0)
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp), modifier = Modifier.padding(top = 12.dp)) {
        Column(Modifier.padding(14.dp)) {
            when {
                feature.api.endsWith("/profile") -> {
                    ActionField("Họ và tên", name) { name = it }; ActionField("Ngày sinh", birthDate) { birthDate = it }; ActionField("Giới tính", sex) { sex = it }; ActionField("Số điện thoại", phone) { phone = it }; ActionField("Địa chỉ", address) { address = it }
                    ActionButton("Lưu hồ sơ", loading) { submit({ api.updateProfile(name, birthDate, sex, phone, address) }, "Đã lưu hồ sơ vào database.") }
                }
                feature.api == "/api/v1/me/appointments" && feature.title.contains("Đặt") -> {
                    ActionField("ID ca khám", shiftId) { shiftId = it }; ActionField("Bắt đầu (yyyy-MM-ddTHH:mm:ss)", startsAt) { startsAt = it }; ActionField("Kết thúc (yyyy-MM-ddTHH:mm:ss)", endsAt) { endsAt = it }; ActionField("Lý do khám", reason) { reason = it }
                    ActionButton("Xác nhận đặt lịch", loading) { submit({ api.bookAppointment(shiftId.toLongOrNull() ?: 0, epoch(startsAt), epoch(endsAt), reason) }, "Đã đặt lịch và ghi vào database.") }
                }
                feature.api == "/api/v1/me/appointments" -> {
                    ActionField("ID lịch hẹn", id) { id = it }; ActionField("Phiên bản", version) { version = it }
                    ActionButton("Huỷ lịch hẹn", loading) { submit({ api.cancelAppointment(id.toLongOrNull() ?: 0, version.toLongOrNull() ?: 0) }, "Đã huỷ lịch hẹn trong database.") }
                }
                feature.api.contains("medication-reminders") -> {
                    ActionField("ID thuốc", medicationId) { medicationId = it }; ActionField("Liều dùng", doseText) { doseText = it }; ActionField("Ngày bắt đầu (yyyy-MM-dd)", startsOn) { startsOn = it }; ActionField("Giờ uống (HH:mm)", localTime) { localTime = it }
                    ActionButton("Lưu nhắc uống thuốc", loading) { submit({ api.createMedicationReminder(medicationId.toLongOrNull() ?: 0, doseText, startsOn, localTime) }, "Đã lưu nhắc uống thuốc vào database.") }
                    Spacer(Modifier.height(6.dp)); ActionField("ID nhắc thuốc để ghi nhận", id) { id = it }; ActionButton("Đã uống", loading) { submit({ api.recordMedicationIntake(id.toLongOrNull() ?: 0) }, "Đã ghi nhận lần uống thuốc.") }; ActionButton("Dừng nhắc thuốc", loading) { submit({ api.stopMedicationReminder(id.toLongOrNull() ?: 0) }, "Đã dừng nhắc thuốc.") }
                }
                feature.api.contains("appointment-reminders") -> {
                    ActionField("Múi giờ", timezone) { timezone = it }; ActionField("Nhắc trước (phút)", leadMinutes) { leadMinutes = it }
                    ActionButton("Lưu cài đặt nhắc lịch", loading) { submit({ api.updateAppointmentReminderSettings(true, timezone, leadMinutes.toIntOrNull() ?: 60) }, "Đã lưu cài đặt nhắc lịch.") }
                }
                feature.api.contains("notifications") -> {
                    ActionField("ID thông báo", id) { id = it }; ActionButton("Đánh dấu đã đọc", loading) { submit({ api.markNotificationRead(id.toLongOrNull() ?: 0) }, "Đã đánh dấu thông báo đã đọc.") }
                }
                else -> Text("Màn hình này chỉ đọc dữ liệu; thao tác ghi tương ứng chưa có trong contract backend.", color = Color(0xFF788782))
            }
        }
    }
}

@Composable
private fun ActionField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(value, onValueChange, label = { Text(label) }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), singleLine = true)
}

@Composable
private fun ActionButton(label: String, loading: Boolean, onClick: () -> Unit) {
    Button(enabled = !loading, onClick = onClick, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF145D50))) { Text(if (loading) "Đang lưu…" else label) }
}

@Composable
fun AuthScreen(api: MedicareApiClient, onLogin: (ClientIdentity) -> Unit) {
    val scope = rememberCoroutineScope()
    var register by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(Color(0xFFDCEFE8)).padding(28.dp), verticalArrangement = Arrangement.Center) {
        Text("✦", style = MaterialTheme.typography.displaySmall, color = Color(0xFF55A993))
        Text("MediCare", style = MaterialTheme.typography.headlineLarge, color = Color(0xFF23443C))
        Text("Đăng nhập để tiếp tục chăm sóc sức khỏe của bạn.", style = MaterialTheme.typography.titleMedium, color = Color(0xFF29594E))
        Spacer(Modifier.height(24.dp))
        if (register) OutlinedTextField(fullName, { fullName = it }, label = { Text("Họ và tên") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Mật khẩu") },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (showPassword) "Ẩn mật khẩu" else "Hiện mật khẩu",
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) Text(error!!, color = Color(0xFF9C3B2F), modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(14.dp))
        Button(enabled = !loading, onClick = { scope.launch { loading = true; error = null; runCatching { if (register) api.register(email, fullName, password) else api.login(email, password) }.onSuccess { onLogin(it) }.onFailure { error = if (it is ApiException) it.message else "Không thể kết nối backend" }; loading = false } }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF145D50))) { Text(if (loading) "Đang kết nối…" else if (register) "Tạo tài khoản" else "Đăng nhập") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { register = !register; error = null }, modifier = Modifier.fillMaxWidth()) { Text(if (register) "Đã có tài khoản? Đăng nhập" else "Tạo tài khoản patient") }
        Spacer(Modifier.height(14.dp))
        Text("Kết nối trực tiếp tới backend MediCare.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF628278))
    }
}
