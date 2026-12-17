package com.medicare.android.feature.booking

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.MessageBanner
import com.medicare.android.core.ui.ScreenHeader
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun BookingScreen(
    api: MedicareApiClient,
    initialDoctorId: Long?,
    onBack: () -> Unit,
    onBooked: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var doctors by remember { mutableStateOf<List<PublicDoctorDto>>(emptyList()) }
    var clinics by remember { mutableStateOf<Map<Long, ClinicDto>>(emptyMap()) }
    var selectedDoctorId by remember(initialDoctorId) { mutableStateOf(initialDoctorId) }
    var slots by remember { mutableStateOf<List<AvailabilitySlotDto>>(emptyList()) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var selectedSlot by remember { mutableStateOf<AvailabilitySlotDto?>(null) }
    var reason by remember { mutableStateOf("") }
    var loadingDoctors by remember { mutableStateOf(true) }
    var loadingSlots by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var slotError by remember { mutableStateOf<String?>(null) }
    var bookingError by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var bookedAppointment by remember { mutableStateOf<AppointmentDto?>(null) }
    var activeDeposit by remember { mutableStateOf<DepositDto?>(null) }

    LaunchedEffect(Unit) {
        loadingDoctors = true
        runCatching {
            coroutineScope {
                val d = async { api.searchDoctors() }
                val c = async { runCatching { api.listClinics() }.getOrDefault(emptyList()) }
                doctors = d.await()
                clinics = c.await().associateBy { it.id }
                if (selectedDoctorId == null) selectedDoctorId = doctors.firstOrNull()?.id
            }
        }.onFailure { slotError = it.message ?: "Không thể tải danh sách bác sĩ." }
        loadingDoctors = false
    }

    LaunchedEffect(selectedDoctorId, refreshKey) {
        val docId = selectedDoctorId ?: return@LaunchedEffect
        loadingSlots = true
        selectedSlot = null
        slotError = null
        val now = System.currentTimeMillis() / 1000
        runCatching { api.listDoctorAvailability(docId, now, now + 180L * 86400) }
            .onSuccess { list ->
                slots = list
                val dates = list.map { MedicareFormatters.formatDate(it.startsAt) }.distinct()
                if (selectedDate == null || selectedDate !in dates) {
                    selectedDate = dates.firstOrNull()
                }
            }
            .onFailure { slotError = it.message ?: "Không thể tải khung giờ khám." }
        loadingSlots = false
    }

    val groupedByDate = remember(slots) {
        slots.groupBy { MedicareFormatters.formatDate(it.startsAt) }
    }
    val dateKeys = remember(groupedByDate) { groupedByDate.keys.toList() }
    val daySlots = remember(groupedByDate, selectedDate) {
        selectedDate?.let { groupedByDate[it] }.orEmpty()
    }

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "ĐẶT LỊCH KHÁM",
            title = "Chọn khung giờ khám",
            subtitle = "Chọn bác sĩ, chọn ngày và ca khám 30 phút còn trống.",
            onBack = onBack,
            onRefresh = { refreshKey++ },
        )

        MessageBanner(successMessage, isError = false)
        MessageBanner(bookingError ?: slotError, isError = true)

        when {
            loadingDoctors -> LoadingState("Đang tải danh sách bác sĩ...")
            doctors.isEmpty() -> EmptyState("Chưa có bác sĩ khả dụng", "Hiện chưa có bác sĩ nào mở lịch khám.")
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item {
                    MedicareCard {
                        Text("1. Chọn bác sĩ", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(doctors, key = { it.id }) { doc ->
                                FilterChip(
                                    selected = selectedDoctorId == doc.id,
                                    onClick = { selectedDoctorId = doc.id; selectedDate = null; bookingError = null },
                                    label = { Text(doc.fullName) },
                                )
                            }
                        }
                    }
                }

                item {
                    MedicareCard {
                        Text("2. Chọn ngày & khung giờ trống", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        when {
                            loadingSlots -> LoadingState("Đang kiểm tra lịch trống...")
                            slots.isEmpty() -> Text(
                                "Bác sĩ hiện chưa có ca khám trống trong thời gian tới. Vui lòng chọn bác sĩ khác.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MedicareColors.Muted,
                            )
                            else -> {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(dateKeys) { dateLabel ->
                                        val count = groupedByDate[dateLabel]?.size ?: 0
                                        FilterChip(
                                            selected = selectedDate == dateLabel,
                                            onClick = { selectedDate = dateLabel; selectedSlot = null },
                                            label = { Text("$dateLabel ($count ca)") },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    daySlots.chunked(2).forEach { pair ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            pair.forEach { slot ->
                                                val chosen = selectedSlot?.id == slot.id
                                                val clinicName = clinics[slot.clinicId]?.name ?: "Cơ sở khám"
                                                val timePart = MedicareFormatters.formatTimeRange(slot.startsAt, slot.endsAt).substringAfter("· ").trim()
                                                Surface(
                                                    onClick = { selectedSlot = slot; bookingError = null },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (chosen) MedicareColors.MintSoft else MedicareColors.Background,
                                                    border = BorderStroke(1.dp, if (chosen) MedicareColors.Primary else MedicareColors.Line),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Column(Modifier.padding(12.dp)) {
                                                        Text(
                                                            timePart,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = if (chosen) MedicareColors.PrimaryDark else MedicareColors.DeepInk,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                        Text(clinicName, style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted, maxLines = 1)
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    MedicareCard {
                        Text("3. Lý do khám", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Triệu chứng hoặc mục đích khám (tuỳ chọn)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            enabled = !submitting && selectedSlot != null,
                            onClick = {
                                val slot = selectedSlot ?: return@Button
                                scope.launch {
                                    submitting = true
                                    bookingError = null
                                    runCatching {
                                        api.bookAppointment(slot.id, slot.startsAt, slot.endsAt, reason)
                                    }.onSuccess { appt ->
                                        successMessage = "Đặt lịch khám thành công! Bạn có thể quét mã QR đặt cọc ngay."
                                        bookedAppointment = appt
                                    }.onFailure {
                                        bookingError = it.message ?: "Không thể đặt lịch khám."
                                        refreshKey++
                                    }
                                    submitting = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                        ) {
                            Text(if (submitting) "Đang xác nhận..." else "Xác nhận đặt lịch")
                        }
                    }
                }
            }
        }
    }

    bookedAppointment?.let { appt ->
        CreateDepositDialog(
            api = api,
            appointmentId = appt.id,
            appointmentCode = appt.code,
            onDismiss = {
                bookedAppointment = null
                onBooked()
            },
            onCreated = { dep ->
                bookedAppointment = null
                activeDeposit = dep
            },
        )
    }

    activeDeposit?.let { dep ->
        DepositQrDialog(
            api = api,
            initialDeposit = dep,
            onDismiss = {
                activeDeposit = null
                onBooked()
            },
            onUpdated = { activeDeposit = it },
        )
    }
}
