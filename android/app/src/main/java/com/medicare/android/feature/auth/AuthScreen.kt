package com.medicare.android.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.network.ApiException
import com.medicare.android.core.network.ClientIdentity
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.ui.MessageBanner
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(api: MedicareApiClient, onLogin: (ClientIdentity) -> Unit) {
    val scope = rememberCoroutineScope()
    var isRegister by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MedicareColors.Mint)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.MedicalServices, contentDescription = null, tint = MedicareColors.Primary, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("MediCare", style = MaterialTheme.typography.headlineLarge, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isRegister) "Tạo tài khoản bệnh nhân để theo dõi sức khỏe và đặt lịch khám." else "Đăng nhập để tiếp tục chăm sóc sức khỏe mỗi ngày.",
            style = MaterialTheme.typography.bodyLarge,
            color = MedicareColors.DeepInk.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(24.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                MessageBanner(error, isError = true)
                if (isRegister) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Họ và tên") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Mật khẩu") },
                    supportingText = if (isRegister) {
                        { Text("Tối thiểu 12 ký tự") }
                    } else null,
                    singleLine = true,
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
                Spacer(Modifier.height(18.dp))
                Button(
                    enabled = !loading,
                    onClick = {
                        val trimmedEmail = email.trim()
                        if (trimmedEmail.isBlank() || password.isBlank() || (isRegister && fullName.isBlank())) {
                            error = "Vui lòng điền đầy đủ thông tin."
                            return@Button
                        }
                        if (!trimmedEmail.contains("@") || !trimmedEmail.substringAfter("@").contains(".")) {
                            error = "Địa chỉ email chưa đúng định dạng."
                            return@Button
                        }
                        if (isRegister && password.length < 12) {
                            error = "Mật khẩu đăng ký cần tối thiểu 12 ký tự."
                            return@Button
                        }
                        if (password.length > 128) {
                            error = "Mật khẩu không được vượt quá 128 ký tự."
                            return@Button
                        }
                        scope.launch {
                            loading = true
                            error = null
                            runCatching {
                                if (isRegister) api.register(trimmedEmail, fullName, password) else api.login(trimmedEmail, password)
                            }.onSuccess { onLogin(it) }
                                .onFailure { error = if (it is ApiException) it.message else "Không thể kết nối tới máy chủ MediCare." }
                            loading = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                ) {
                    Text(if (loading) "Đang xử lý..." else if (isRegister) "Tạo tài khoản" else "Đăng nhập")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { isRegister = !isRegister; error = null },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(if (isRegister) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký ngay")
                }
            }
        }
    }
}

@Composable
fun NonPatientRoleScreen(identity: ClientIdentity, onLogout: () -> Unit) {
    val roleLabel = when {
        identity.roles.contains("admin") -> "Quản trị viên"
        identity.roles.contains("doctor") -> "Bác sĩ"
        else -> identity.roles.joinToString(", ")
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MedicareColors.Background)
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(MedicareColors.Mint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.MedicalServices, contentDescription = null, tint = MedicareColors.Primary)
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Tài khoản $roleLabel",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MedicareColors.DeepInk,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Ứng dụng Android hiện dành cho tài khoản Bệnh nhân. Với tài khoản ${identity.fullName} ($roleLabel), vui lòng sử dụng giao diện Web MediCare để quản lý lịch làm việc, bệnh án hoặc hệ thống.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MedicareColors.Muted,
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                ) {
                    Text("Đăng xuất để đổi tài khoản")
                }
            }
        }
    }
}
