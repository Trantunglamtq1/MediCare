package com.medicare.android.feature.reminders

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.network.AppointmentReminderDto
import com.medicare.android.core.network.AppointmentReminderSettingsDto
import com.medicare.android.core.network.MedicationIntakeDto
import com.medicare.android.core.network.MedicationReminderPlanDto
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.network.PrescriptionItemDto
import com.medicare.android.core.network.ReminderTimeDto
import com.medicare.android.core.ui.DatePickerField
import com.medicare.android.core.ui.EmptyState
import com.medicare.android.core.ui.ErrorState
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.MessageBanner
import com.medicare.android.core.ui.ScreenHeader
import com.medicare.android.core.ui.StatusPill
import com.medicare.android.core.ui.TimePickerField
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(api: MedicareApiClient, initialTab: Int = 0) {
    val scope = rememberCoroutineScope()
    var tabIndex by remember(initialTab) { mutableIntStateOf(initialTab) }
    var settings by remember { mutableStateOf<AppointmentReminderSettingsDto?>(null) }
    var apptReminders by remember { mutableStateOf<List<AppointmentReminderDto>>(emptyList()) }
    var medPlans by remember { mutableStateOf<List<MedicationReminderPlanDto>>(emptyList()) }
    var prescribedItems by remember { mutableStateOf<List<PrescriptionItemDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var banner by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    var showCreatePlan by remember { mutableStateOf(false) }
    var editPlan by remember { mutableStateOf<MedicationReminderPlanDto?>(null) }
    var historyPlan by remember { mutableStateOf<MedicationReminderPlanDto?>(null) }
    var stopPlanTarget by remember { mutableStateOf<MedicationReminderPlanDto?>(null) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        runCatching {
            coroutineScope {
                val s = async { api.getAppointmentReminderSettings() }
                val a = async { api.listAppointmentReminders() }
                val m = async { api.listMedicationReminders() }
                val p = async { runCatching { api.listPrescriptions() }.getOrDefault(emptyList()) }
                settings = s.await()
                apptReminders = a.await()
                medPlans = m.await()
                prescribedItems = p.await().flatMap { it.items }
            }
        }.onFailure { error = it.message ?: "Không thể tải dữ liệu nhắc nhở." }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "NHẮC NHỞ CHĂM SÓC",
            title = "Nhắc lịch & thuốc",
            subtitle = "Quản lý nhắc lịch khám, tái khám và kế hoạch uống thuốc mỗi ngày.",
            onRefresh = { refreshKey++ },
        )

        TabRow(selectedTabIndex = tabIndex, containerColor = MedicareColors.Background) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Nhắc lịch khám") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Nhắc uống thuốc (${medPlans.size})") })
        }
        Spacer(Modifier.height(12.dp))
        MessageBanner(banner, isError = false)
        MessageBanner(actionError, isError = true)

        when {
            loading -> LoadingState("Đang tải nhắc nhở...")
            error != null -> ErrorState(error!!) { refreshKey++ }
            else -> PullToRefreshBox(
                isRefreshing = loading,
                onRefresh = { refreshKey++ },
                modifier = Modifier.fillMaxSize(),
            ) {
                if (tabIndex == 0) {
                    AppointmentRemindersTab(
                        settings = settings,
                        reminders = apptReminders,
                        onSaveSettings = { enabled, leadMinutes, timezone ->
                            scope.launch {
                                actionError = null
                                runCatching { api.updateAppointmentReminderSettings(enabled, timezone, leadMinutes) }
                                    .onSuccess { settings = it; banner = "Đã cập nhật cài đặt nhắc lịch khám."; refreshKey++ }
                                    .onFailure { actionError = it.message ?: "Không thể lưu cài đặt." }
                            }
                        },
                    )
                } else {
                    MedicationRemindersTab(
                        plans = medPlans,
                        onCreateNew = { showCreatePlan = true; banner = null; actionError = null },
                        onRecordIntake = { plan, status ->
                            val dueEpoch = MedicationScheduleCalculator.latestDueScheduledEpoch(plan, System.currentTimeMillis() / 1000)
                            if (dueEpoch == null) {
                                banner = null
                                actionError = "Chưa đến khung giờ uống thuốc nào của kế hoạch ${plan.medicationName} để ghi nhận."
                                return@MedicationRemindersTab
                            }
                            scope.launch {
                                actionError = null
                                banner = null
                                runCatching { api.recordMedicationIntake(plan.id, status, dueEpoch) }
                                    .onSuccess {
                                        banner = if (status == "taken") {
                                            "Đã ghi nhận đã uống ${plan.medicationName} (liều ${MedicareFormatters.formatDateTime(dueEpoch)})."
                                        } else {
                                            "Đã ghi nhận bỏ qua liều ${plan.medicationName} (${MedicareFormatters.formatDateTime(dueEpoch)})."
                                        }
                                    }
                                    .onFailure { actionError = it.message ?: "Không thể ghi nhận lần uống." }
                            }
                        },
                        onEdit = { editPlan = it },
                        onHistory = { historyPlan = it },
                        onStop = { stopPlanTarget = it },
                    )
                }
            }
        }
    }

    if (showCreatePlan) {
        CreateMedicationPlanDialog(
            prescribedItems = prescribedItems,
            onDismiss = { showCreatePlan = false },
            onSubmit = { medicationId, prescriptionItemId, doseText, startsOn, endsOn, localTime ->
                api.createMedicationReminder(
                    medicationId = medicationId,
                    prescriptionItemId = prescriptionItemId,
                    doseText = doseText,
                    startsOn = startsOn,
                    endsOn = endsOn,
                    timezone = "Asia/Ho_Chi_Minh",
                    times = listOf(ReminderTimeDto(localTime, 127)),
                )
                showCreatePlan = false
                banner = "Đã tạo kế hoạch nhắc uống thuốc."
                refreshKey++
            },
        )
    }

    editPlan?.let { plan ->
        EditMedicationPlanDialog(
            plan = plan,
            onDismiss = { editPlan = null },
            onSubmit = { updatedTimes, status ->
                val timesChanged = updatedTimes != plan.times
                api.updateMedicationReminder(
                    id = plan.id,
                    startsOn = if (timesChanged) plan.startsOn else null,
                    endsOn = if (timesChanged) plan.endsOn else null,
                    timezone = if (timesChanged) plan.timezone else null,
                    times = if (timesChanged) updatedTimes else null,
                    status = status,
                )
                editPlan = null
                banner = "Đã cập nhật kế hoạch nhắc uống thuốc."
                refreshKey++
            },
        )
    }

    historyPlan?.let { plan ->
        IntakeHistoryDialog(api = api, plan = plan, onDismiss = { historyPlan = null })
    }

    stopPlanTarget?.let { plan ->
        AlertDialog(
            onDismissRequest = { stopPlanTarget = null },
            title = { Text("Dừng nhắc uống thuốc?") },
            text = { Text("Kế hoạch nhắc cho ${plan.medicationName} sẽ dừng lại. Lịch sử các lần uống đã ghi nhận vẫn được giữ nguyên.") },
            confirmButton = {
                Button(
                    onClick = {
                        stopPlanTarget = null
                        scope.launch {
                            actionError = null
                            runCatching { api.stopMedicationReminder(plan.id) }
                                .onSuccess { banner = "Đã dừng kế hoạch nhắc uống thuốc."; refreshKey++ }
                                .onFailure { actionError = it.message ?: "Không thể dừng kế hoạch." }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.Danger),
                ) { Text("Dừng nhắc") }
            },
            dismissButton = { TextButton(onClick = { stopPlanTarget = null }) { Text("Huỷ") } },
        )
    }
}

@Composable
private fun AppointmentRemindersTab(
    settings: AppointmentReminderSettingsDto?,
    reminders: List<AppointmentReminderDto>,
    onSaveSettings: (Boolean, Int, String) -> Unit,
) {
    var enabled by remember(settings) { mutableStateOf(settings?.enabled ?: true) }
    var leadMinutes by remember(settings) { mutableIntStateOf(settings?.leadMinutes ?: 60) }
    val timezone = settings?.timezone ?: "Asia/Ho_Chi_Minh"
    val leadOptions = listOf(15, 30, 60, 120, 1440)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            MedicareCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Nhắc tự động trước giờ khám", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.SemiBold)
                        Text("Áp dụng cho lịch hẹn và chỉ định tái khám.", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Spacer(Modifier.height(10.dp))
                Text("Nhắc trước", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(leadOptions) { mins ->
                        val label = if (mins >= 60) "${mins / 60} giờ" else "$mins phút"
                        FilterChip(selected = leadMinutes == mins, onClick = { leadMinutes = mins }, label = { Text(label) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSaveSettings(enabled, leadMinutes, timezone) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                ) {
                    Text("Lưu cài đặt nhắc lịch")
                }
            }
        }

        if (reminders.isEmpty()) {
            item {
                EmptyState("Chưa có lịch nhắc sắp tới", "Khi bạn có lịch hẹn đã xác nhận hoặc chỉ định tái khám, nhắc nhở sẽ tự động hiển thị tại đây.")
            }
        } else {
            items(reminders, key = { it.id }) { rem ->
                MedicareCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(MedicareFormatters.reminderSourceLabel(rem.sourceType), style = MaterialTheme.typography.titleSmall, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                        StatusPill(rem.status)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Thời gian khám: ${MedicareFormatters.formatDateTime(rem.sourceStartsAt)}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk)
                    Text("Giờ nhắc: ${MedicareFormatters.formatDateTime(rem.reminderAt)} (trước ${rem.leadMinutes} phút)", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                }
            }
        }
    }
}

@Composable
private fun MedicationRemindersTab(
    plans: List<MedicationReminderPlanDto>,
    onCreateNew: () -> Unit,
    onRecordIntake: (MedicationReminderPlanDto, String) -> Unit,
    onEdit: (MedicationReminderPlanDto) -> Unit,
    onHistory: (MedicationReminderPlanDto) -> Unit,
    onStop: (MedicationReminderPlanDto) -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Button(
                onClick = onCreateNew,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
            ) {
                Text("+ Tạo kế hoạch nhắc uống thuốc")
            }
        }
        if (plans.isEmpty()) {
            item {
                EmptyState(
                    title = "Chưa có kế hoạch uống thuốc",
                    subtitle = "Tạo lịch nhắc theo đơn thuốc bác sĩ kê để không quên liều mỗi ngày.",
                )
            }
        } else {
            items(plans, key = { it.id }) { plan ->
                val isStopped = plan.status.lowercase() in setOf("stopped", "completed")
                MedicareCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(plan.medicationName, style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                            Text("Liều dùng: ${plan.doseText}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.PrimaryDark)
                        }
                        StatusPill(plan.status)
                    }
                    Spacer(Modifier.height(6.dp))
                    val scheduleText = plan.times.joinToString(" · ") { "${it.localTime} (${MedicareFormatters.weekdaysLabel(it.weekdaysMask)})" }
                    Text("Lịch nhắc: $scheduleText", style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk)
                    Text(
                        "Hiệu lực: Từ ${MedicareFormatters.formatIsoDate(plan.startsOn)}" +
                            (plan.endsOn?.let { " đến ${MedicareFormatters.formatIsoDate(it)}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MedicareColors.Muted,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (!isStopped) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onRecordIntake(plan, "taken") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.Primary),
                            ) { Text("Đã uống") }
                            OutlinedButton(onClick = { onRecordIntake(plan, "skipped") }, modifier = Modifier.weight(1f)) {
                                Text("Bỏ qua")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onHistory(plan) }, modifier = Modifier.weight(1f)) { Text("Lịch sử uống") }
                        if (!isStopped) {
                            TextButton(onClick = { onEdit(plan) }, modifier = Modifier.weight(1f)) { Text("Điều chỉnh") }
                            TextButton(onClick = { onStop(plan) }, modifier = Modifier.weight(1f)) { Text("Dừng", color = MedicareColors.Danger) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateMedicationPlanDialog(
    prescribedItems: List<PrescriptionItemDto>,
    onDismiss: () -> Unit,
    onSubmit: suspend (Long, Long?, String, String, String?, String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedItem by remember { mutableStateOf(prescribedItems.firstOrNull()) }
    var manualMedId by remember { mutableStateOf(selectedItem?.medicationId?.toString() ?: "") }
    var doseText by remember { mutableStateOf(selectedItem?.doseText ?: "1 viên") }
    var startsOn by remember { mutableStateOf(LocalDate.now().toString()) }
    var endsOn by remember { mutableStateOf("") }
    var localTime by remember { mutableStateOf("08:00") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tạo nhắc uống thuốc", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MessageBanner(error, isError = true)
                if (prescribedItems.isNotEmpty()) {
                    Text("Chọn thuốc từ đơn của bạn", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(prescribedItems, key = { it.id }) { item ->
                            FilterChip(
                                selected = selectedItem?.id == item.id,
                                onClick = {
                                    selectedItem = item
                                    manualMedId = item.medicationId.toString()
                                    doseText = item.doseText
                                },
                                label = { Text(item.medicationName) },
                            )
                        }
                    }
                } else {
                    Text(
                        "Bạn chưa có đơn thuốc nào từ bác sĩ. Nếu có mã thuốc hệ thống, bạn có thể nhập bên dưới.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedicareColors.Muted,
                    )
                    OutlinedTextField(
                        value = manualMedId,
                        onValueChange = { manualMedId = it },
                        label = { Text("Mã số thuốc") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(value = doseText, onValueChange = { doseText = it }, label = { Text("Liều dùng") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                TimePickerField(label = "Giờ uống", localTime = localTime, onTimeSelected = { localTime = it })
                DatePickerField(label = "Ngày bắt đầu", isoDate = startsOn, onDateSelected = { startsOn = it })
                DatePickerField(label = "Ngày kết thúc (tuỳ chọn)", isoDate = endsOn, onDateSelected = { endsOn = it }, allowClear = true)
            }
        },
        confirmButton = {
            Button(
                enabled = !saving,
                onClick = {
                    val medId = selectedItem?.medicationId ?: manualMedId.toLongOrNull()
                    if (medId == null || medId <= 0 || doseText.isBlank() || localTime.isBlank()) {
                        error = "Vui lòng chọn thuốc, nhập liều dùng và giờ uống hợp lệ."
                        return@Button
                    }
                    scope.launch {
                        saving = true
                        error = null
                        runCatching { onSubmit(medId, selectedItem?.id, doseText, startsOn, endsOn.ifBlank { null }, localTime) }
                            .onFailure { error = it.message ?: "Không thể tạo nhắc uống thuốc." }
                        saving = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
            ) { Text(if (saving) "Đang lưu..." else "Lưu kế hoạch") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
    )
}

@Composable
private fun EditMedicationPlanDialog(
    plan: MedicationReminderPlanDto,
    onDismiss: () -> Unit,
    onSubmit: suspend (List<ReminderTimeDto>, String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val timeRegex = remember { Regex("^([01]\\d|2[0-3]):[0-5]\\d$") }
    var times by remember(plan) {
        mutableStateOf(plan.times.ifEmpty { listOf(ReminderTimeDto("08:00", 127)) })
    }
    var newTimeText by remember { mutableStateOf("") }
    var paused by remember(plan) { mutableStateOf(plan.status.equals("paused", ignoreCase = true)) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Điều chỉnh ${plan.medicationName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MessageBanner(error, isError = true)
                Text("Các khung giờ nhắc (HH:mm)", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                times.forEachIndexed { idx, slot ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TimePickerField(
                            label = "Giờ #${idx + 1}",
                            localTime = slot.localTime,
                            onTimeSelected = { updated ->
                                times = times.mapIndexed { i, item -> if (i == idx) item.copy(localTime = updated) else item }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (times.size > 1) {
                            TextButton(onClick = { times = times.filterIndexed { i, _ -> i != idx } }) {
                                Text("Xoá", color = MedicareColors.Danger)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TimePickerField(
                        label = "Giờ mới",
                        localTime = newTimeText.ifBlank { "20:00" },
                        onTimeSelected = { newTimeText = it },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            val trimmed = newTimeText.ifBlank { "20:00" }.trim()
                            if (!timeRegex.matches(trimmed)) {
                                error = "Giờ uống phải theo định dạng HH:mm."
                                return@OutlinedButton
                            }
                            if (times.any { it.localTime == trimmed }) {
                                error = "Khung giờ $trimmed đã tồn tại."
                                return@OutlinedButton
                            }
                            error = null
                            times = times + ReminderTimeDto(trimmed, times.firstOrNull()?.weekdaysMask ?: 127)
                            newTimeText = ""
                        },
                    ) { Text("+ Thêm") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Tạm dừng nhắc nhở", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = paused, onCheckedChange = { paused = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving,
                onClick = {
                    val cleaned = times.map { it.copy(localTime = it.localTime.trim()) }
                    if (cleaned.isEmpty() || cleaned.any { !timeRegex.matches(it.localTime) }) {
                        error = "Vui lòng nhập các khung giờ hợp lệ theo định dạng HH:mm."
                        return@Button
                    }
                    scope.launch {
                        saving = true
                        error = null
                        runCatching { onSubmit(cleaned, if (paused) "paused" else "active") }
                            .onFailure { error = it.message ?: "Không thể cập nhật kế hoạch." }
                        saving = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
            ) { Text(if (saving) "Đang lưu..." else "Lưu thay đổi") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
    )
}

@Composable
private fun IntakeHistoryDialog(api: MedicareApiClient, plan: MedicationReminderPlanDto, onDismiss: () -> Unit) {
    var items by remember { mutableStateOf<List<MedicationIntakeDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(plan.id) {
        loading = true
        runCatching { api.listMedicationIntakes(plan.id) }
            .onSuccess { items = it }
            .onFailure { error = it.message ?: "Không thể tải lịch sử uống thuốc." }
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lịch sử uống ${plan.medicationName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    loading -> Text("Đang tải lịch sử...", color = MedicareColors.Muted)
                    error != null -> Text(error!!, color = MedicareColors.Danger)
                    items.isEmpty() -> Text("Chưa có lần uống nào được ghi nhận.", color = MedicareColors.Muted)
                    else -> items.forEach { intake ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(MedicareFormatters.formatDateTime(intake.takenAt ?: intake.scheduledAt), style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk, fontWeight = FontWeight.Medium)
                                Text(intake.doseSnapshot, style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                            }
                            StatusPill(intake.status)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Đóng") } },
    )
}
