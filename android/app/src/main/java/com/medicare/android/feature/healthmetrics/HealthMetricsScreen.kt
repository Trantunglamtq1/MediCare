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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun HealthMetricsScreen() {
    val repository = remember { DemoHealthMetricsRepository() }
    val rows = remember { listOf(
        HealthMetricSummary(MetricType.WEIGHT, "68.4", measuredAt = "2 ngày trước"),
        HealthMetricSummary(MetricType.BLOOD_PRESSURE, "118", "76", "4 ngày trước"),
        HealthMetricSummary(MetricType.HEART_RATE, "72", measuredAt = "5 ngày trước"),
    ) }
    Column(Modifier.fillMaxSize().background(Color(0xFFF7F9F7)).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("THEO DÕI SỨC KHỎE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF77918A))
        Text("Chỉ số của tôi", style = MaterialTheme.typography.headlineLarge, color = Color(0xFF23443C))
        Text("Theo dõi những thay đổi nhỏ mỗi ngày.", color = Color(0xFF788782))
        Spacer(Modifier.height(20.dp))
        Button(onClick = {}, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF145D50))) { Text("+  Ghi nhận chỉ số") }
        Spacer(Modifier.height(22.dp))
        Text("LẦN ĐO GẦN ĐÂY", style = MaterialTheme.typography.labelSmall, color = Color(0xFF77918A))
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(rows) { MetricRow(it) } }
    }
}

@Composable
private fun MetricRow(row: HealthMetricSummary) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(17.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column { Text(row.type.label, style = MaterialTheme.typography.titleMedium, color = Color(0xFF31554B)); Text(row.measuredAt, style = MaterialTheme.typography.bodySmall, color = Color(0xFF91A09A)) }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) { Text(if (row.secondary == null) row.primary else "${row.primary}/${row.secondary}", style = MaterialTheme.typography.titleMedium, color = Color(0xFF237D6C)); Text(row.type.unit, style = MaterialTheme.typography.bodySmall, color = Color(0xFF91A09A)) }
        }
    }
}
