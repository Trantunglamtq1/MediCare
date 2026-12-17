package com.medicare.android.feature.results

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.medicare.android.core.network.FollowUpOrderDto
import com.medicare.android.core.network.MedicalRecordDto
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.network.PrescriptionDto
import com.medicare.android.core.ui.EmptyState
import com.medicare.android.core.ui.ErrorState
import com.medicare.android.core.ui.InfoRow
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.ScreenHeader
import com.medicare.android.core.ui.SectionDivider
import com.medicare.android.core.ui.StatusPill
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Composable
fun MedicalResultsScreen(
    api: MedicareApiClient,
    onBack: () -> Unit,
    onOpenBooking: (Long?) -> Unit,
    onOpenMedicationReminders: () -> Unit,
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var records by remember { mutableStateOf<List<MedicalRecordDto>>(emptyList()) }
    var prescriptions by remember { mutableStateOf<List<PrescriptionDto>>(emptyList()) }
    var followUps by remember { mutableStateOf<List<FollowUpOrderDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    var detailRecord by remember { mutableStateOf<MedicalRecordDto?>(null) }
    var detailPrescription by remember { mutableStateOf<PrescriptionDto?>(null) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        runCatching {
            coroutineScope {
                val r = async { api.listMedicalRecords() }
                val p = async { api.listPrescriptions() }
                val f = async { api.listFollowUps() }
                records = r.await()
                prescriptions = p.await()
                followUps = f.await()
            }
        }.onFailure { error = it.message ?: "Không thể tải hồ sơ y tế." }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "HỒ SƠ Y TẾ",
            title = "Kết quả & đơn thuốc",
            subtitle = "Xem bệnh án đã công bố, đơn thuốc và lịch chỉ định tái khám.",
            onBack = onBack,
            onRefresh = { refreshKey++ },
        )

        TabRow(selectedTabIndex = tabIndex, containerColor = MedicareColors.Background) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Bệnh án (${records.size})") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Đơn thuốc (${prescriptions.size})") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Tái khám (${followUps.size})") })
        }
        Spacer(Modifier.height(14.dp))

        when {
            loading -> LoadingState("Đang tải hồ sơ y tế...")
            error != null -> ErrorState(error!!) { refreshKey++ }
            tabIndex == 0 -> {
                if (records.isEmpty()) {
                    EmptyState("Chưa có bệnh án", "Bệnh án do bác sĩ hoàn tất sẽ hiển thị tại đây.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(records, key = { it.id }) { rec ->
                            MedicareCard(onClick = { detailRecord = rec }) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(MedicareFormatters.formatDate(rec.createdAt), style = MaterialTheme.typography.labelMedium, color = MedicareColors.Muted)
                                    StatusPill(rec.status)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(rec.chiefComplaint.ifBlank { "Hồ sơ khám bệnh" }, style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                                if (!rec.diagnosisNotes.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Chẩn đoán: ${rec.diagnosisNotes}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.PrimaryDark)
                                }
                                if (!rec.treatmentNotes.isNullOrBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text("Điều trị: ${rec.treatmentNotes}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
            tabIndex == 1 -> {
                if (prescriptions.isEmpty()) {
                    EmptyState("Chưa có đơn thuốc", "Đơn thuốc do bác sĩ kê sẽ xuất hiện tại đây.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(prescriptions, key = { it.id }) { rx ->
                            MedicareCard(onClick = { detailPrescription = rx }) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(rx.code, style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                                    StatusPill(rx.status)
                                }
                                Text("Ngày kê: ${MedicareFormatters.formatDate(rx.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                                Spacer(Modifier.height(8.dp))
                                rx.items.take(3).forEach { item ->
                                    Text("• ${item.medicationName} — ${item.doseText} (${item.quantity})", style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk)
                                }
                                if (rx.items.size > 3) {
                                    Text("và ${rx.items.size - 3} loại thuốc khác...", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Primary)
                                }
                                if (!rx.notes.isNullOrBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Ghi chú: ${rx.notes}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                if (followUps.isEmpty()) {
                    EmptyState("Chưa có chỉ định tái khám", "Khi bác sĩ hẹn lịch tái khám, thông tin sẽ xuất hiện ở đây.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(followUps, key = { it.id }) { order ->
                            MedicareCard {
                                Text(order.code, style = MaterialTheme.typography.labelMedium, color = MedicareColors.Muted)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Khung thời gian đề xuất: ${MedicareFormatters.formatDate(order.startsAt)} - ${MedicareFormatters.formatDate(order.endsAt)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MedicareColors.DeepInk,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (!order.notes.isNullOrBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Lời dặn của bác sĩ: ${order.notes}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                                }
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onOpenBooking(order.doctorId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                                ) {
                                    Text("Đặt lịch tái khám")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { detailRecord = null },
            title = { Text("Chi tiết bệnh án", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow("Ngày lập", MedicareFormatters.formatDateTime(rec.createdAt))
                    InfoRow("Trạng thái", MedicareFormatters.statusLabel(rec.status))
                    SectionDivider()
                    DetailBlock("Lý do khám", rec.chiefComplaint)
                    DetailBlock("Khám lâm sàng", rec.examinationNotes)
                    DetailBlock("Chẩn đoán", rec.diagnosisNotes)
                    DetailBlock("Kế hoạch điều trị", rec.treatmentNotes)
                    DetailBlock("Theo dõi & ghi chú", rec.observationsNotes)
                }
            },
            confirmButton = { TextButton(onClick = { detailRecord = null }) { Text("Đóng") } },
        )
    }

    detailPrescription?.let { rx ->
        AlertDialog(
            onDismissRequest = { detailPrescription = null },
            title = { Text("Đơn thuốc ${rx.code}", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow("Ngày kê", MedicareFormatters.formatDateTime(rx.createdAt))
                    InfoRow("Trạng thái", MedicareFormatters.statusLabel(rx.status))
                    if (!rx.notes.isNullOrBlank()) InfoRow("Ghi chú", rx.notes)
                    SectionDivider()
                    rx.items.forEach { item ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(item.medicationName, style = MaterialTheme.typography.titleSmall, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                            Text("Liều dùng: ${item.doseText} · ${MedicareFormatters.routeLabel(item.route)}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.PrimaryDark)
                            val freq = item.frequencyText?.let { "$it · " }.orEmpty()
                            val days = if (item.durationDays > 0) "${item.durationDays} ngày · " else ""
                            Text("${freq}${days}Số lượng: ${item.quantity}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                            if (!item.instructions.isNullOrBlank()) {
                                Text("Hướng dẫn: ${item.instructions}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { detailPrescription = null; onOpenMedicationReminders() },
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                ) {
                    Text("Tạo nhắc uống thuốc")
                }
            },
            dismissButton = { TextButton(onClick = { detailPrescription = null }) { Text("Đóng") } },
        )
    }
}

@Composable
private fun DetailBlock(title: String, content: String?) {
    Column {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted, fontWeight = FontWeight.SemiBold)
        Text(content?.takeIf { it.isNotBlank() } ?: "Không có ghi nhận", style = MaterialTheme.typography.bodyMedium, color = MedicareColors.DeepInk)
    }
}
