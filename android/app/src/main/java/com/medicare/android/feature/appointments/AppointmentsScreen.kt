package com.medicare.android.feature.appointments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.network.AppointmentDto
import com.medicare.android.core.network.AvailabilitySlotDto
import com.medicare.android.core.network.ClinicDto
import com.medicare.android.core.network.DepositDto
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.network.PublicDoctorDto
import com.medicare.android.feature.deposits.CreateDepositDialog
import com.medicare.android.feature.deposits.DepositQrDialog
import com.medicare.android.core.ui.EmptyState
import com.medicare.android.core.ui.ErrorState
import com.medicare.android.core.ui.InfoRow
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.MessageBanner
import com.medicare.android.core.ui.ScreenHeader
import com.medicare.android.core.ui.StatusPill
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsScreen(
    api: MedicareApiClient,
    onBookNew: () -> Unit,
    onOpenVisits: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var appointments by remember { mutableStateOf<List<AppointmentDto>>(emptyList()) }
    var depositsByAppointment by remember { mutableStateOf<Map<Long, DepositDto>>(emptyMap()) }
    var doctorMap by remember { mutableStateOf<Map<Long, PublicDoctorDto>>(emptyMap()) }
    var clinicMap by remember { mutableStateOf<Map<Long, ClinicDto>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var banner by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var cancelTarget by remember { mutableStateOf<AppointmentDto?>(null) }
    var rescheduleTarget by remember { mutableStateOf<AppointmentDto?>(null) }
    var detailTarget by remember { mutableStateOf<AppointmentDto?>(null) }
    var createDepositFor by remember { mutableStateOf<AppointmentDto?>(null) }
    var qrDepositTarget by remember { mutableStateOf<DepositDto?>(null) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        runCatching {
            coroutineScope {
                val a = async { api.listAppointments() }
                val dep = async { runCatching { api.listDeposits() }.getOrDefault(emptyList()) }
                val d = async { runCatching { api.searchDoctors() }.getOrDefault(emptyList()) }
                val c = async { runCatching { api.listClinics() }.getOrDefault(emptyList()) }
                appointments = a.await()
                depositsByAppointment = dep.await().groupBy { it.appointmentId }.mapValues { (_, list) ->
                    list.firstOrNull { it.status == "paid" }
                        ?: list.firstOrNull { it.status == "pending" }
                        ?: list.first()
                }
                doctorMap = d.await().associateBy { it.id }
                clinicMap = c.await().associateBy { it.id }
            }
        }.onFailure { error = it.message ?: "Không thể tải danh sách lịch hẹn." }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "LỊCH KHÁM CỦA TÔI",
            title = "Lịch hẹn",
            subtitle = "Theo dõi, đổi giờ hoặc huỷ các lịch khám sắp tới.",
            onRefresh = { refreshKey++ },
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onBookNew,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("+ Đặt lịch mới")
            }
            OutlinedButton(
                onClick = onOpenVisits,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Lịch sử khám")
            }
        }
        Spacer(Modifier.height(12.dp))
        MessageBanner(banner, isError = false)
        MessageBanner(actionError, isError = true)

        when {
            loading -> LoadingState("Đang tải lịch hẹn...")
            error != null -> ErrorState(error!!) { refreshKey++ }
            appointments.isEmpty() -> EmptyState(
                title = "Chưa có lịch hẹn nào",
                subtitle = "Bạn có thể tìm bác sĩ và đặt khung giờ khám phù hợp ngay bây giờ.",
                actionLabel = "Đặt lịch khám",
                onAction = onBookNew,
            )
            else -> PullToRefreshBox(
                isRefreshing = loading,
                onRefresh = { refreshKey++ },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(appointments, key = { it.id }) { appt ->
                        val doctorName = doctorMap[appt.doctorId]?.fullName ?: "Bác sĩ phụ trách"
                        val clinicName = clinicMap[appt.clinicId]?.name ?: "Cơ sở MediCare"
                        val nowSec = System.currentTimeMillis() / 1000
                        val canModify = appt.status.lowercase() in setOf("booked", "pending", "pending_confirmation", "requested", "confirmed") && appt.startsAt > nowSec
                        val deposit = depositsByAppointment[appt.id]
                        MedicareCard(onClick = { detailTarget = appt }) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = appt.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MedicareColors.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusPill(appt.status)
                            }
                        Spacer(Modifier.height(6.dp))
                        Text(doctorName, style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                        Text(clinicName, style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            MedicareFormatters.formatTimeRange(appt.startsAt, appt.endsAt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MedicareColors.PrimaryDark,
                            fontWeight = FontWeight.Medium,
                        )
                        if (deposit != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Đặt cọc: ${MedicareFormatters.formatVnd(deposit.amountMinor)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MedicareColors.DeepInk,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                StatusPill(deposit.status, MedicareFormatters.depositStatusLabel(deposit.status))
                            }
                        }
                        if (!appt.reason.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Lý do: ${appt.reason}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                        }
                        if (canModify) {
                            Spacer(Modifier.height(12.dp))
                            if (deposit == null || deposit.status in setOf("expired", "cancelled", "refunded")) {
                                Button(
                                    onClick = { createDepositFor = appt },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.Primary),
                                ) {
                                    Text("Đặt cọc qua mã QR")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { qrDepositTarget = deposit },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(if (deposit.status == "pending") "Mở mã VietQR thanh toán" else "Xem biên lai đặt cọc")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { rescheduleTarget = appt }, modifier = Modifier.weight(1f)) {
                                    Text("Đổi lịch")
                                }
                                OutlinedButton(
                                    onClick = { cancelTarget = appt },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MedicareColors.Danger),
                                ) {
                                    Text("Huỷ lịch")
                                }
                            }
                        } else if (deposit != null) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { qrDepositTarget = deposit },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Xem biên lai đặt cọc")
                            }
                        }
                    }
                }
            }
            }
        }
    }

    detailTarget?.let { appt ->
        val doctorName = doctorMap[appt.doctorId]?.fullName ?: "Bác sĩ phụ trách"
        val clinicName = clinicMap[appt.clinicId]?.name ?: "Cơ sở MediCare"
        AlertDialog(
            onDismissRequest = { detailTarget = null },
            title = { Text("Chi tiết lịch hẹn", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow("Mã lịch hẹn", appt.code)
                    InfoRow("Bác sĩ", doctorName)
                    InfoRow("Cơ sở", clinicName)
                    InfoRow("Thời gian", MedicareFormatters.formatTimeRange(appt.startsAt, appt.endsAt))
                    InfoRow("Trạng thái", MedicareFormatters.statusLabel(appt.status))
                    InfoRow("Lý do khám", appt.reason)
                }
            },
            confirmButton = { TextButton(onClick = { detailTarget = null }) { Text("Đóng") } },
        )
    }

    cancelTarget?.let { appt ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("Xác nhận huỷ lịch hẹn?") },
            text = { Text("Lịch hẹn ${appt.code} lúc ${MedicareFormatters.formatTimeRange(appt.startsAt, appt.endsAt)} sẽ được huỷ.") },
            confirmButton = {
                Button(
                    onClick = {
                        cancelTarget = null
                        scope.launch {
                            actionError = null
                            banner = null
                            runCatching { api.cancelAppointment(appt.id, appt.version) }
                                .onSuccess { banner = "Đã huỷ lịch hẹn thành công."; refreshKey++ }
                                .onFailure { actionError = it.message ?: "Không thể huỷ lịch hẹn." }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.Danger),
                ) { Text("Huỷ lịch") }
            },
            dismissButton = { TextButton(onClick = { cancelTarget = null }) { Text("Giữ lại") } },
        )
    }

    rescheduleTarget?.let { appt ->
        RescheduleDialog(
            api = api,
            appointment = appt,
            onDismiss = { rescheduleTarget = null },
            onRescheduled = {
                rescheduleTarget = null
                banner = "Đã cập nhật khung giờ lịch hẹn mới."
                actionError = null
                refreshKey++
            },
        )
    }

    createDepositFor?.let { appt ->
        CreateDepositDialog(
            api = api,
            appointmentId = appt.id,
            appointmentCode = appt.code,
            onDismiss = { createDepositFor = null },
            onCreated = { dep ->
                createDepositFor = null
                qrDepositTarget = dep
                refreshKey++
            },
        )
    }

    qrDepositTarget?.let { dep ->
        DepositQrDialog(
            api = api,
            initialDeposit = dep,
            onDismiss = { qrDepositTarget = null },
            onUpdated = {
                qrDepositTarget = it
                refreshKey++
            },
            onCreateNew = {
                val appt = appointments.firstOrNull { it.id == dep.appointmentId }
                qrDepositTarget = null
                if (appt != null) createDepositFor = appt
            },
        )
    }
}

@Composable
private fun RescheduleDialog(
    api: MedicareApiClient,
    appointment: AppointmentDto,
    onDismiss: () -> Unit,
    onRescheduled: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var slots by remember { mutableStateOf<List<AvailabilitySlotDto>>(emptyList()) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<AvailabilitySlotDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(appointment.id) {
        loading = true
        val now = System.currentTimeMillis() / 1000
        runCatching { api.listDoctorAvailability(appointment.doctorId, now, now + 180L * 86400) }
            .onSuccess { list ->
                val filtered = list.filter { it.id != appointment.shiftId }
                slots = filtered
                selectedDate = filtered.map { MedicareFormatters.formatDate(it.startsAt) }.firstOrNull()
            }
            .onFailure { error = it.message ?: "Không thể tải khung giờ trống." }
        loading = false
    }

    val groupedByDate = remember(slots) { slots.groupBy { MedicareFormatters.formatDate(it.startsAt) } }
    val dateKeys = remember(groupedByDate) { groupedByDate.keys.toList() }
    val daySlots = remember(groupedByDate, selectedDate) { selectedDate?.let { groupedByDate[it] }.orEmpty() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chọn khung giờ mới", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MessageBanner(error, isError = true)
                when {
                    loading -> Text("Đang tải khung giờ trống...", color = MedicareColors.Muted)
                    slots.isEmpty() -> Text("Hiện chưa có khung giờ trống khác của bác sĩ này.", color = MedicareColors.Muted)
                    else -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(dateKeys) { dateLabel ->
                                val count = groupedByDate[dateLabel]?.size ?: 0
                                FilterChip(
                                    selected = selectedDate == dateLabel,
                                    onClick = { selectedDate = dateLabel; selected = null },
                                    label = { Text("$dateLabel ($count)") },
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            daySlots.chunked(2).forEach { pair ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { slot ->
                                        val chosen = selected?.id == slot.id
                                        val timePart = MedicareFormatters.formatTimeRange(slot.startsAt, slot.endsAt).substringAfter("· ").trim()
                                        Surface(
                                            onClick = { selected = slot },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (chosen) MedicareColors.MintSoft else MedicareColors.Background,
                                            border = BorderStroke(1.dp, if (chosen) MedicareColors.Primary else MedicareColors.Line),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = timePart,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (chosen) MedicareColors.PrimaryDark else MedicareColors.DeepInk,
                                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier.padding(10.dp),
                                            )
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving && selected != null,
                onClick = {
                    val slot = selected ?: return@Button
                    scope.launch {
                        saving = true
                        error = null
                        runCatching {
                            api.rescheduleAppointment(appointment.id, appointment.version, slot.id, slot.startsAt, slot.endsAt)
                        }.onSuccess { onRescheduled() }
                            .onFailure { error = it.message ?: "Không thể đổi lịch hẹn." }
                        saving = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
            ) {
                Text(if (saving) "Đang lưu..." else "Xác nhận đổi")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
    )
}
