package com.medicare.android.feature.healthmetrics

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.medicare.android.core.network.MedicareApiClient
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun HealthMetricsScreen(api: MedicareApiClient) {
    val repository = remember(api) { ApiHealthMetricsRepository(api) }
    var rows by remember { mutableStateOf<List<HealthMetricSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var retryKey by remember { mutableStateOf(0) }
    var showForm by remember { mutableStateOf(false) }
    var weight by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(repository, retryKey) {
        loading = true
        error = null
        runCatching { repository.list() }.onSuccess { rows = it }.onFailure { error = it.message ?: "Không thể tải dữ liệu" }
        loading = false
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFF7F9F7)).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("THEO DÕI SỨC KHỎE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF77918A))
        Text("Chỉ số của tôi", style = MaterialTheme.typography.headlineLarge, color = Color(0xFF23443C))
        Text("Dữ liệu được tải trực tiếp từ backend MediCare.", color = Color(0xFF788782))
        Spacer(Modifier.height(20.dp))
        Button(onClick = { showForm = !showForm }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF145D50))) { Text(if (showForm) "Đóng biểu mẫu" else "+  Ghi nhận cân nặng") }
        if (showForm) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(weight, { weight = it }, label = { Text("Cân nặng (kg)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it }, label = { Text("Ghi chú") }, modifier = Modifier.fillMaxWidth())
            Button(enabled = !saving, onClick = { val value = weight.toDoubleOrNull(); if (value == null || value <= 0) { error = "Nhập cân nặng hợp lệ" } else { scope.launch { saving = true; error = null; runCatching { repository.createWeight(value, note.ifBlank { null }) }.onSuccess { showForm = false; weight = ""; note = ""; retryKey++ }.onFailure { error = it.message ?: "Không thể lưu chỉ số" }; saving = false } } }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF237D6C))) { Text(if (saving) "Đang lưu…" else "Lưu vào backend") }
        }
        Spacer(Modifier.height(20.dp))
        when {
            loading -> CircularProgressIndicator(color = Color(0xFF145D50))
            error != null -> Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EC)), shape = RoundedCornerShape(14.dp)) { Column(Modifier.padding(18.dp)) { Text("Không thể tải dữ liệu", style = MaterialTheme.typography.titleMedium); Text(error!!); Spacer(Modifier.height(10.dp)); Button(onClick = { retryKey++ }) { Text("Thử lại") } } }
            rows.isEmpty() -> Text("Chưa có chỉ số nào trong tài khoản.", color = Color(0xFF788782))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(rows) { MetricRow(it) } }
        }
    }
}

@Composable
private fun MetricRow(row: HealthMetricSummary) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(17.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column { Text(row.type.label, style = MaterialTheme.typography.titleMedium, color = Color(0xFF31554B)); Text(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(row.measuredAt * 1000)), style = MaterialTheme.typography.bodySmall, color = Color(0xFF91A09A)) }
            Column { Text(if (row.secondary == null) row.primary else "${row.primary}/${row.secondary}", style = MaterialTheme.typography.titleMedium, color = Color(0xFF237D6C)); Text(row.type.unit, style = MaterialTheme.typography.bodySmall, color = Color(0xFF91A09A)) }
        }
    }
}
