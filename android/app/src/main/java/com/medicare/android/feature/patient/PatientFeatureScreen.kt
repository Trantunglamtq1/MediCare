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
        Button(onClick = onPrimary, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF145D50))) { Text("+  Thực hiện thao tác") }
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
