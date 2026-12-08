package com.medicare.android.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(userName: String, onHealthClick: () -> Unit, onSearchDoctors: () -> Unit, onBooking: () -> Unit, onResults: () -> Unit, onNotifications: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFFF7F9F7)).padding(24.dp)) {
        Text("CHÀO BUỔI SÁNG", style = MaterialTheme.typography.labelSmall, color = Color(0xFF77918A))
        Text("Chào $userName.", style = MaterialTheme.typography.headlineLarge, color = Color(0xFF23443C))
        Text("Dữ liệu và thao tác của bạn được lấy từ backend MediCare.", color = Color(0xFF788782))
        Spacer(Modifier.height(28.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFDCEFE8)), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(22.dp)) {
                Text("TIẾP THEO", style = MaterialTheme.typography.labelSmall, color = Color(0xFF628278))
                Text("Ghi nhận chỉ số hôm nay", style = MaterialTheme.typography.titleLarge, color = Color(0xFF29594E))
                Text("Mở nhật ký chỉ số và tải dữ liệu hiện tại.", color = Color(0xFF628278))
                Spacer(Modifier.height(18.dp))
                Button(onClick = onHealthClick, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF145D50))) { Text("Mở nhật ký  →") }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickCard("⌕", "Tìm bác sĩ", "Chọn chuyên khoa", onSearchDoctors)
            QuickCard("◷", "Lịch hẹn", "Đặt hoặc xem lịch", onBooking)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickCard("◫", "Kết quả", "Bệnh án & đơn thuốc", onResults)
            QuickCard("♢", "Thông báo", "Xem cập nhật mới", onNotifications)
        }
    }
}

@Composable
private fun RowScope.QuickCard(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(16.dp)) { Text(icon, color = Color(0xFF237D6C)); Text(title, style = MaterialTheme.typography.titleMedium); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF788782)) }
    }
}
