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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class PatientFeature(
    val eyebrow: String,
    val title: String,
    val description: String,
    val api: String,
    val available: Boolean,
    val rows: List<Pair<String, String>> = emptyList(),
)

@Composable
fun PatientFeatureScreen(feature: PatientFeature, onPrimary: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().background(Color(0xFFF7F9F7)).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text(feature.eyebrow, style = MaterialTheme.typography.labelSmall, color = Color(0xFF77918A))
        Text(feature.title, style = MaterialTheme.typography.headlineLarge, color = Color(0xFF23443C))
        Text(feature.description, color = Color(0xFF788782))
        Spacer(Modifier.height(16.dp))
        Card(colors = CardDefaults.cardColors(containerColor = if (feature.available) Color(0xFFEAF6F0) else Color(0xFFF8F1E5)), shape = RoundedCornerShape(12.dp)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (feature.available) "●" else "○", color = if (feature.available) Color(0xFF237D6C) else Color(0xFFA07B46))
                Column(Modifier.padding(start = 10.dp)) {
                    Text(if (feature.available) "API đã sẵn sàng" else "UI đã thiết kế, chờ API", style = MaterialTheme.typography.labelLarge, color = Color(0xFF31584E))
                    Text(feature.api, style = MaterialTheme.typography.bodySmall, color = Color(0xFF8B9B95))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = onPrimary, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF145D50))) { Text("${if (feature.available) "+  Thực hiện" else "+  Xem flow demo"}") }
        Spacer(Modifier.height(20.dp))
        Text("NỘI DUNG GẦN ĐÂY", style = MaterialTheme.typography.labelSmall, color = Color(0xFF77918A))
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(feature.rows) { (title, detail) -> Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) { Row(Modifier.fillMaxWidth().padding(17.dp), horizontalArrangement = Arrangement.SpaceBetween) { Column { Text(title, style = MaterialTheme.typography.titleMedium, color = Color(0xFF31554B)); Text(detail, style = MaterialTheme.typography.bodySmall, color = Color(0xFF91A09A)) }; OutlinedButton(onClick = onPrimary) { Text("Xem") } } } } }
    }
}

@Composable
fun AuthScreen(onLogin: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFFDCEFE8)).padding(28.dp), verticalArrangement = Arrangement.Center) {
        Text("✦", style = MaterialTheme.typography.displaySmall, color = Color(0xFF55A993))
        Text("MediCare", style = MaterialTheme.typography.headlineLarge, color = Color(0xFF23443C))
        Text("Chăm sóc sức khỏe bắt đầu từ việc lắng nghe chính mình.", style = MaterialTheme.typography.titleMedium, color = Color(0xFF29594E))
        Spacer(Modifier.height(30.dp))
        Button(onClick = onLogin, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF145D50))) { Text("Đăng nhập") }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text("Tạo tài khoản") }
        Spacer(Modifier.height(14.dp))
        Text("Demo UI · Auth API F01 sẽ được nối ở bước integration.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF628278))
    }
}
