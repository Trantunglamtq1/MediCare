package com.medicare.android.feature.deposits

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.network.DepositDto
import com.medicare.android.core.network.DepositSettingsDto
import com.medicare.android.core.network.MedicareApiClient
import com.medicare.android.core.ui.EmptyState
import com.medicare.android.core.ui.ErrorState
import com.medicare.android.core.ui.InfoRow
import com.medicare.android.core.ui.LoadingState
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import com.medicare.android.core.ui.MessageBanner
import com.medicare.android.core.ui.QrCodeView
import com.medicare.android.core.ui.ScreenHeader
import com.medicare.android.core.ui.SectionDivider
import com.medicare.android.core.ui.StatusPill
import com.medicare.android.core.ui.saveQrBitmapToGallery
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private const val MIN_DEPOSIT_MINOR = 10_000L
private const val MAX_DEPOSIT_MINOR = 100_000_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepositsScreen(api: MedicareApiClient, onBack: () -> Unit) {
    var statusFilter by remember { mutableStateOf<String?>(null) }
    var deposits by remember { mutableStateOf<List<DepositDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var selectedDeposit by remember { mutableStateOf<DepositDto?>(null) }
    var recreateForDeposit by remember { mutableStateOf<DepositDto?>(null) }

    LaunchedEffect(statusFilter, refreshKey) {
        loading = true
        error = null
        runCatching { api.listDeposits(statusFilter) }
            .onSuccess { deposits = it }
            .onFailure { error = it.message ?: "Không thể tải danh sách giao dịch đặt cọc." }
        loading = false
    }

    val filters = listOf(
        null to "Tất cả",
        "pending" to "Chờ thanh toán",
        "paid" to "Đã thanh toán",
        "expired" to "Hết hạn",
        "refunded" to "Đã hoàn cọc",
        "cancelled" to "Đã huỷ",
    )

    Column(Modifier.fillMaxSize().background(MedicareColors.Background).padding(horizontal = 20.dp)) {
        ScreenHeader(
            eyebrow = "THANH TOÁN VIETQR",
            title = "Đặt cọc lịch khám",
            subtitle = "Theo dõi mã QR đặt cọc, trạng thái chuyển khoản và hoàn cọc.",
            onBack = onBack,
            onRefresh = { refreshKey++ },
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filters) { (key, label) ->
                FilterChip(
                    selected = statusFilter == key,
                    onClick = { statusFilter = key },
                    label = { Text(label) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        when {
            loading -> LoadingState("Đang tải giao dịch đặt cọc...")
            error != null -> ErrorState(error!!) { refreshKey++ }
            deposits.isEmpty() -> EmptyState(
                title = "Chưa có giao dịch đặt cọc nào",
                subtitle = "Bạn có thể tạo mã QR đặt cọc ngay sau khi đặt lịch hoặc từ màn hình Lịch hẹn.",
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
                    items(deposits, key = { it.id }) { dep ->
                        MedicareCard(onClick = { selectedDeposit = dep }) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(dep.code, style = MaterialTheme.typography.labelMedium, color = MedicareColors.Muted)
                                StatusPill(dep.status, MedicareFormatters.depositStatusLabel(dep.status))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                MedicareFormatters.formatVnd(dep.amountMinor),
                                style = MaterialTheme.typography.titleLarge,
                                color = MedicareColors.PrimaryDark,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("Lịch hẹn: ${dep.appointmentCode}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.DeepInk)
                            Text("${dep.bankName} · ${dep.transferContent}", style = MaterialTheme.typography.bodySmall, color = MedicareColors.Muted)
                            Spacer(Modifier.height(4.dp))
                            Text("Tạo lúc: ${MedicareFormatters.formatDateTime(dep.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                        }
                    }
                }
            }
        }
    }

    selectedDeposit?.let { dep ->
        DepositQrDialog(
            api = api,
            initialDeposit = dep,
            onDismiss = { selectedDeposit = null },
            onUpdated = {
                selectedDeposit = it
                refreshKey++
            },
            onCreateNew = {
                selectedDeposit = null
                recreateForDeposit = dep
            },
        )
    }

    recreateForDeposit?.let { dep ->
        CreateDepositDialog(
            api = api,
            appointmentId = dep.appointmentId,
            appointmentCode = dep.appointmentCode,
            onDismiss = { recreateForDeposit = null },
            onCreated = { created ->
                recreateForDeposit = null
                selectedDeposit = created
                refreshKey++
            },
        )
    }
}

@Composable
fun CreateDepositDialog(
    api: MedicareApiClient,
    appointmentId: Long,
    appointmentCode: String,
    onDismiss: () -> Unit,
    onCreated: (DepositDto) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf<DepositSettingsDto?>(null) }
    var amountText by remember { mutableStateOf("100000") }
    var loading by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        runCatching { api.getDepositSettings() }
            .onSuccess {
                settings = it
                amountText = it.defaultAmountMinor.toString()
            }
        loading = false
    }

    val presets = listOf(100_000L, 150_000L, 200_000L, 300_000L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Đặt cọc lịch khám", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Lịch hẹn $appointmentCode · Hệ thống sẽ sinh mã VietQR chuẩn kèm nội dung chuyển khoản tự động.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MedicareColors.Muted,
                )
                MessageBanner(error, isError = true)
                if (loading) {
                    Text("Đang tải mức cọc mặc định...", color = MedicareColors.Muted)
                } else {
                    settings?.let { cfg ->
                        Text(
                            "Mặc định phòng khám: ${MedicareFormatters.formatVnd(cfg.defaultAmountMinor)} (hạn QR ${cfg.expiryMinutes} phút)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MedicareColors.Primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presets) { preset ->
                            FilterChip(
                                selected = amountText == preset.toString(),
                                onClick = { amountText = preset.toString() },
                                label = { Text(MedicareFormatters.formatVnd(preset)) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit) },
                        label = { Text("Số tiền đặt cọc (VND)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !submitting && !loading,
                onClick = {
                    val trimmed = amountText.trim()
                    if (trimmed.isEmpty()) {
                        error = "Vui lòng nhập số tiền đặt cọc."
                        return@Button
                    }
                    val amount = trimmed.toLongOrNull()
                    if (amount == null || amount > MAX_DEPOSIT_MINOR) {
                        error = "Số tiền cọc tối đa là ${MedicareFormatters.formatVnd(MAX_DEPOSIT_MINOR)}."
                        return@Button
                    }
                    if (amount < MIN_DEPOSIT_MINOR) {
                        error = "Số tiền cọc tối thiểu là ${MedicareFormatters.formatVnd(MIN_DEPOSIT_MINOR)}."
                        return@Button
                    }
                    scope.launch {
                        submitting = true
                        error = null
                        runCatching { api.createAppointmentDeposit(appointmentId, amount) }
                            .onSuccess { onCreated(it) }
                            .onFailure { error = it.message ?: "Không thể tạo mã QR đặt cọc." }
                        submitting = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
            ) {
                Text(if (submitting) "Đang tạo QR..." else "Tạo mã QR")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Để sau") } },
    )
}

@Composable
fun DepositQrDialog(
    api: MedicareApiClient,
    initialDeposit: DepositDto,
    onDismiss: () -> Unit,
    onUpdated: (DepositDto) -> Unit,
    onCreateNew: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var deposit by remember(initialDeposit.id) { mutableStateOf(initialDeposit) }
    var nowSec by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    var busy by remember { mutableStateOf(false) }
    var savingImage by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(deposit.id, deposit.status) {
        var ticks = 0
        while (deposit.status == "pending") {
            nowSec = System.currentTimeMillis() / 1000
            if (nowSec >= deposit.expiresAt) {
                runCatching { api.getDeposit(deposit.id) }
                    .onSuccess {
                        deposit = it
                        onUpdated(it)
                    }
                break
            }
            if (ticks > 0 && ticks % 5 == 0) {
                runCatching { api.getDeposit(deposit.id) }
                    .onSuccess { refreshed ->
                        if (refreshed.status != deposit.status || refreshed.version != deposit.version) {
                            deposit = refreshed
                            onUpdated(refreshed)
                            if (refreshed.status == "paid") {
                                message = "Thanh toán đặt cọc đã được hệ thống xác nhận!"
                            }
                        }
                    }
            }
            ticks++
            delay(1000)
        }
    }

    val remaining = (deposit.expiresAt - nowSec).coerceAtLeast(0L)
    val mins = remaining / 60
    val secs = remaining % 60
    val countdownText = String.format(Locale.US, "%02d:%02d", mins, secs)
    val isPendingActive = deposit.status == "pending" && remaining > 0L
    val isExpired = deposit.status == "expired" || (deposit.status == "pending" && remaining <= 0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Quét mã VietQR", fontWeight = FontWeight.Bold)
                val pillStatus = if (isExpired) "expired" else deposit.status
                StatusPill(pillStatus, MedicareFormatters.depositStatusLabel(pillStatus))
            }
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MessageBanner(message, isError = false)
                MessageBanner(error, isError = true)

                if (isPendingActive) {
                    QrCodeView(payload = deposit.qrPayload, size = 210.dp)
                    Surface(
                        color = MedicareColors.MintSoft,
                        shape = RoundedCornerShape(99.dp),
                    ) {
                        Text(
                            text = "Mã QR hết hạn sau $countdownText · Tự động cập nhật",
                            color = MedicareColors.PrimaryDark,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    OutlinedButton(
                        enabled = !savingImage,
                        onClick = {
                            scope.launch {
                                savingImage = true
                                error = null
                                saveQrBitmapToGallery(context, deposit.qrPayload, deposit.code)
                                    .onSuccess { message = it }
                                    .onFailure { error = it.message ?: "Không thể lưu ảnh mã QR." }
                                savingImage = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, tint = MedicareColors.Primary)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text(if (savingImage) "Đang lưu ảnh..." else "Lưu ảnh mã VietQR về máy")
                    }
                } else if (isExpired) {
                    Surface(color = MedicareColors.DangerSoft, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Mã QR đặt cọc đã hết hạn", color = MedicareColors.Danger, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Vui lòng tạo mã VietQR mới để tiếp tục đặt cọc cho lịch hẹn này.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MedicareColors.DeepInk,
                            )
                        }
                    }
                } else if (deposit.status == "paid") {
                    Surface(color = MedicareColors.SuccessSoft, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Thanh toán đặt cọc thành công", color = MedicareColors.PrimaryDark, fontWeight = FontWeight.Bold)
                            Text(
                                MedicareFormatters.formatVnd(deposit.amountMinor),
                                style = MaterialTheme.typography.titleLarge,
                                color = MedicareColors.Primary,
                                fontWeight = FontWeight.Bold,
                            )
                            deposit.providerReference?.let {
                                Text("Mã giao dịch: $it", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                            }
                        }
                    }
                }

                Column(Modifier.fillMaxWidth()) {
                    SectionDivider()
                    InfoRow("Số tiền", MedicareFormatters.formatVnd(deposit.amountMinor))
                    InfoRow("Ngân hàng", deposit.bankName)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            InfoRow("Số tài khoản", deposit.accountNumber)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(deposit.accountNumber))
                            message = "Đã sao chép số tài khoản."
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Sao chép số tài khoản", tint = MedicareColors.Primary)
                        }
                    }
                    InfoRow("Chủ tài khoản", deposit.accountHolder)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            InfoRow("Nội dung CK", deposit.transferContent)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(deposit.transferContent))
                            message = "Đã sao chép nội dung chuyển khoản."
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Sao chép", tint = MedicareColors.Primary)
                        }
                    }
                    InfoRow("Mã lịch hẹn", deposit.appointmentCode)
                    deposit.paidAt?.let { InfoRow("Thanh toán lúc", MedicareFormatters.formatDateTime(it)) }
                    deposit.refundReason?.let { InfoRow("Lý do hoàn cọc", it) }
                }

                if (isPendingActive) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                error = null
                                runCatching { api.confirmDepositSandbox(deposit.id, deposit.version) }
                                    .onSuccess {
                                        deposit = it
                                        message = "Đã xác nhận thanh toán đặt cọc thành công!"
                                        onUpdated(it)
                                    }
                                    .onFailure { error = it.message ?: "Không thể xác nhận thanh toán." }
                                busy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                    ) {
                        Text(if (busy) "Đang xác nhận..." else "Xác nhận đã chuyển khoản (Sandbox)")
                    }
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                error = null
                                runCatching { api.cancelDeposit(deposit.id, deposit.version) }
                                    .onSuccess {
                                        deposit = it
                                        message = "Đã huỷ yêu cầu đặt cọc."
                                        onUpdated(it)
                                    }
                                    .onFailure { error = it.message ?: "Không thể huỷ yêu cầu đặt cọc." }
                                busy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MedicareColors.Danger),
                    ) {
                        Text("Huỷ yêu cầu cọc")
                    }
                } else if ((isExpired || deposit.status == "cancelled") && onCreateNew != null) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onCreateNew,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MedicareColors.PrimaryDark),
                    ) {
                        Text("Tạo mã VietQR mới")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        },
    )
}
