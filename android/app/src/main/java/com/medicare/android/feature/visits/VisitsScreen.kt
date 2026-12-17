package com.medicare.android.feature.visits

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.network.VisitDto
import com.medicare.android.core.ui.EmptyState
import com.medicare.android.core.ui.ErrorState
import com.medicare.android.core.ui.InfoRow
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.ScreenHeader
import com.medicare.android.core.ui.StatusPill

@Composable
fun VisitsScreen(
    api: MedicareApiClient,
    onBack: () -> Unit,
    onOpenResults: () -> Unit,
) {
    var visits by remember { mutableStateOf<List<VisitDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf<VisitDto?>(null) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        runCatching { api.listVisits() }
            .onSuccess { visits = it }
            .onFailure { error = it.message ?: "Không thể tải lịch sử khám." }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "LỊCH SỬ CHĂM SÓC",
            title = "Lịch sử khám",
            subtitle = "Danh sách các lượt khám đã thực hiện cùng bác sĩ và cơ sở.",
            onBack = onBack,
            onRefresh = { refreshKey++ },
        )

        when {
            loading -> LoadingState("Đang tải lịch sử khám...")
            error != null -> ErrorState(error!!) { refreshKey++ }
            visits.isEmpty() -> EmptyState(
                title = "Chưa có lượt khám nào",
                subtitle = "Sau khi hoàn tất các buổi khám, lịch sử sẽ được lưu lại tại đây.",
            )
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(visits, key = { it.id }) { visit ->
                    MedicareCard(onClick = { detail = visit }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(visit.code, style = MaterialTheme.typography.labelMedium, color = MedicareColors.Muted)
                            StatusPill(visit.status)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(visit.doctorName, style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                        Text(visit.clinicName, style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            MedicareFormatters.formatTimeRange(visit.startsAt, visit.endsAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MedicareColors.PrimaryDark,
                        )
                        if (!visit.recordStatus.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Bệnh án: ${MedicareFormatters.statusLabel(visit.recordStatus)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MedicareColors.Primary,
                            )
                        }
                    }
                }
            }
        }
    }

    detail?.let { visit ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text("Chi tiết lượt khám", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow("Mã lượt khám", visit.code)
                    InfoRow("Bác sĩ phụ trách", visit.doctorName)
                    InfoRow("Cơ sở khám", visit.clinicName)
                    InfoRow("Thời gian", MedicareFormatters.formatTimeRange(visit.startsAt, visit.endsAt))
                    InfoRow("Trạng thái lượt", MedicareFormatters.statusLabel(visit.status))
                    InfoRow("Trạng thái bệnh án", MedicareFormatters.statusLabel(visit.recordStatus))
                }
            },
            confirmButton = {
                TextButton(onClick = { detail = null; onOpenResults() }) { Text("Xem bệnh án & đơn thuốc") }
            },
            dismissButton = {
                TextButton(onClick = { detail = null }) { Text("Đóng") }
            },
        )
    }
}
