package com.medicare.android.feature.healthmetrics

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.ui.EmptyState
import com.medicare.android.core.ui.ErrorState
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.MessageBanner
import com.medicare.android.core.ui.ScreenHeader
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthMetricsScreen(api: MedicareApiClient) {
    val repository = remember(api) { ApiHealthMetricsRepository(api) }
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf<MetricType?>(null) }
    var rows by remember { mutableStateOf<List<HealthMetricItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var banner by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<HealthMetricItem?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var hideTarget by remember { mutableStateOf<HealthMetricItem?>(null) }

    LaunchedEffect(filter, refreshKey) {
        loading = true
        error = null
        runCatching { repository.list(filter) }
            .onSuccess { rows = it }
            .onFailure { error = it.message ?: "Không thể tải chỉ số sức khỏe." }
        loading = false
    }

    val latestWeight = rows.firstOrNull { it.type == MetricType.WEIGHT }
    val latestBp = rows.firstOrNull { it.type == MetricType.BLOOD_PRESSURE }
    val latestHr = rows.firstOrNull { it.type == MetricType.HEART_RATE }
    val chartType = filter ?: rows.firstOrNull()?.type ?: MetricType.WEIGHT

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "THEO DÕI SỨC KHỎE",
            title = "Chỉ số của tôi",
            subtitle = "Ghi nhận và theo dõi 5 chỉ số sức khỏe cá nhân tại nhà.",
            onRefresh = { refreshKey++ },
        )

        Button(
            onClick = { showCreate = true; banner = null },
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
        ) {
            Text("+ Ghi nhận chỉ số mới")
        }
        Spacer(Modifier.height(12.dp))
        MessageBanner(banner, isError = false)

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("Tất cả") })
            }
            items(MetricType.entries) { type ->
                FilterChip(
                    selected = filter == type,
                    onClick = { filter = if (filter == type) null else type },
                    label = { Text(type.label) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        when {
            loading -> LoadingState("Đang tải chỉ số sức khỏe...")
            error != null -> ErrorState(error!!) { refreshKey++ }
            rows.isEmpty() -> EmptyState(
                title = "Chưa có lần đo nào",
                subtitle = "Bắt đầu ghi nhận cân nặng, huyết áp, nhịp tim, chiều cao hoặc đường huyết.",
                actionLabel = "Ghi nhận ngay",
                onAction = { showCreate = true },
            )
            else -> PullToRefreshBox(
                isRefreshing = loading,
                onRefresh = { refreshKey++ },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    if (filter == null) {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SummaryMiniCard("Cân nặng", latestWeight?.let { "${it.primary} kg" } ?: "—", MedicareColors.Mint, Modifier.weight(1f))
                                SummaryMiniCard("Huyết áp", latestBp?.let { "${it.primary}/${it.secondary ?: ""} mmHg" } ?: "—", MedicareColors.Lilac, Modifier.weight(1f))
                                SummaryMiniCard("Nhịp tim", latestHr?.let { "${it.primary} bpm" } ?: "—", MedicareColors.Peach, Modifier.weight(1f))
                            }
                        }
                    }
                    item {
                        HealthMetricTrendChartCard(rows = rows, type = chartType)
                    }
                    items(rows, key = { it.id }) { item ->
                        MedicareCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.type.label, style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
                                    Text(MedicareFormatters.formatDateTime(item.measuredAt), style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val display = if (item.secondary != null) "${item.primary}/${item.secondary}" else item.primary
                                    Text(display, style = MaterialTheme.typography.titleLarge, color = MedicareColors.Primary, fontWeight = FontWeight.Bold)
                                    Text(item.unit, style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                                }
                            }
                            if (!item.note.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Ghi chú: ${item.note}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editing = item }, modifier = Modifier.weight(1f)) { Text("Sửa") }
                                OutlinedButton(
                                    onClick = { hideTarget = item },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MedicareColors.Danger),
                                ) { Text("Ẩn") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate || editing != null) {
        HealthMetricFormDialog(
            initial = editing,
            onDismiss = { showCreate = false; editing = null },
            onSubmit = { type, primary, secondary, note ->
                val target = editing
                if (target != null) {
                    repository.update(target, type, primary, secondary, note)
                    banner = "Đã cập nhật chỉ số ${type.label.lowercase()}."
                } else {
                    repository.create(type, primary, secondary, note)
                    banner = "Đã ghi nhận chỉ số ${type.label.lowercase()}."
                }
                showCreate = false
                editing = null
                refreshKey++
            },
        )
    }

    hideTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { hideTarget = null },
            title = { Text("Ẩn lần đo này?") },
            text = { Text("Lần đo ${target.type.label} lúc ${MedicareFormatters.formatDateTime(target.measuredAt)} sẽ được ẩn khỏi danh sách của bạn.") },
            confirmButton = {
                Button(
                    onClick = {
                        hideTarget = null
                        scope.launch {
                            runCatching { repository.hide(target.id) }
                                .onSuccess { banner = "Đã ẩn lần đo khỏi danh sách."; refreshKey++ }
                                .onFailure { error = it.message ?: "Không thể ẩn lần đo." }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.Danger),
                ) { Text("Ẩn lần đo") }
            },
            dismissButton = { TextButton(onClick = { hideTarget = null }) { Text("Huỷ") } },
        )
    }
}

@Composable
private fun SummaryMiniCard(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    MedicareCard(containerColor = color, modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MedicareColors.DeepInk)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HealthMetricFormDialog(
    initial: HealthMetricItem?,
    onDismiss: () -> Unit,
    onSubmit: suspend (MetricType, Double, Double?, String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var type by remember(initial) { mutableStateOf(initial?.type ?: MetricType.WEIGHT) }
    var primaryText by remember(initial) { mutableStateOf(initial?.primary ?: "") }
    var secondaryText by remember(initial) { mutableStateOf(initial?.secondary ?: "") }
    var note by remember(initial) { mutableStateOf(initial?.note ?: "") }
    var saving by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Ghi nhận chỉ số" else "Cập nhật chỉ số", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MessageBanner(formError, isError = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MetricType.entries) { candidate ->
                        FilterChip(
                            selected = type == candidate,
                            onClick = { type = candidate },
                            label = { Text(candidate.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = primaryText,
                    onValueChange = { primaryText = it },
                    label = {
                        Text(
                            if (type == MetricType.BLOOD_PRESSURE) "Tâm thu (${type.unit})"
                            else "${type.label} (${type.unit})"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (type == MetricType.BLOOD_PRESSURE) {
                    OutlinedTextField(
                        value = secondaryText,
                        onValueChange = { secondaryText = it },
                        label = { Text("Tâm trương (${type.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Ghi chú (tuỳ chọn)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !saving,
                onClick = {
                    val primary = primaryText.replace(',', '.').toDoubleOrNull()
                    val secondary = if (type == MetricType.BLOOD_PRESSURE) secondaryText.replace(',', '.').toDoubleOrNull() else null
                    val validationError = HealthMetricValidator.validate(type, primary, secondary)
                    if (validationError != null) {
                        formError = validationError
                        return@Button
                    }
                    val validPrimary = primary!!
                    scope.launch {
                        saving = true
                        formError = null
                        runCatching { onSubmit(type, validPrimary, secondary, note) }
                            .onFailure { formError = it.message ?: "Không thể lưu chỉ số." }
                        saving = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
            ) {
                Text(if (saving) "Đang lưu..." else "Lưu")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
    )
}
