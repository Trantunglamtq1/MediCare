package com.medicare.android.core.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val vnLocale = Locale("vi", "VN")
private val dateTimeFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm", vnLocale)
private val dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", vnLocale)
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", vnLocale)

object MedicareFormatters {
    fun formatDateTime(epochSeconds: Long?): String {
        if (epochSeconds == null || epochSeconds <= 0L) return "—"
        return Instant.ofEpochSecond(epochSeconds).atZone(ZoneId.systemDefault()).format(dateTimeFmt)
    }

    fun formatDate(epochSeconds: Long?): String {
        if (epochSeconds == null || epochSeconds <= 0L) return "—"
        return Instant.ofEpochSecond(epochSeconds).atZone(ZoneId.systemDefault()).format(dateFmt)
    }

    fun formatTimeRange(startsAt: Long, endsAt: Long): String {
        val zone = ZoneId.systemDefault()
        val start = Instant.ofEpochSecond(startsAt).atZone(zone)
        val end = Instant.ofEpochSecond(endsAt).atZone(zone)
        return "${start.format(dateFmt)} · ${start.format(timeFmt)} - ${end.format(timeFmt)}"
    }

    fun formatIsoDate(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        return runCatching { LocalDate.parse(iso).format(dateFmt) }.getOrDefault(iso)
    }

    fun sexLabel(sex: String?): String = when (sex?.lowercase()) {
        "male", "m" -> "Nam"
        "female", "f" -> "Nữ"
        "other" -> "Khác"
        "unknown" -> "Chưa xác định"
        null, "" -> "Chưa cập nhật"
        else -> sex
    }

    fun statusLabel(status: String?): String = when (status?.lowercase()) {
        "booked", "pending_confirmation", "requested" -> "Chờ xác nhận"
        "pending" -> "Đang chờ"
        "paid" -> "Đã thanh toán"
        "expired" -> "Hết hạn"
        "refunded" -> "Đã hoàn cọc"
        "confirmed" -> "Đã xác nhận"
        "checked_in" -> "Đã tiếp đón"
        "completed", "done" -> "Hoàn tất"
        "cancelled", "canceled" -> "Đã huỷ"
        "no_show" -> "Vắng mặt"
        "rejected" -> "Bị từ chối"
        "rescheduled" -> "Đã đổi lịch"
        "draft" -> "Bản nháp"
        "active" -> "Đang hoạt động"
        "paused" -> "Đang tạm dừng"
        "stopped" -> "Đã dừng"
        "disabled", "locked" -> "Đã khoá"
        "taken" -> "Đã uống"
        "skipped" -> "Đã bỏ qua"
        "scheduled" -> "Đã lên lịch"
        "enqueued", "queued" -> "Đang chờ gửi"
        "sent" -> "Đã gửi"
        "failed" -> "Gửi thất bại"
        "read" -> "Đã đọc"
        "unread" -> "Chưa đọc"
        null, "" -> "—"
        else -> status
    }

    fun depositStatusLabel(status: String?): String = when (status?.lowercase()) {
        "pending" -> "Chờ thanh toán"
        else -> statusLabel(status)
    }

    fun isPositiveStatus(status: String?): Boolean = when (status?.lowercase()) {
        "confirmed", "checked_in", "completed", "done", "active", "taken", "sent", "read", "paid" -> true
        else -> false
    }

    fun isNegativeStatus(status: String?): Boolean = when (status?.lowercase()) {
        "cancelled", "canceled", "rejected", "no_show", "stopped", "disabled", "locked", "failed", "skipped", "expired" -> true
        else -> false
    }

    fun formatVnd(amountMinor: Long): String {
        val formatter = java.text.NumberFormat.getInstance(vnLocale)
        return "${formatter.format(amountMinor)} ₫"
    }

    fun reminderSourceLabel(sourceType: String?): String = when (sourceType?.lowercase()) {
        "appointment" -> "Lịch khám"
        "follow_up", "followup" -> "Lịch tái khám"
        else -> "Lịch hẹn"
    }

    fun notificationChannelLabel(channel: String?): String = when (channel?.lowercase()) {
        "in_app" -> "Trong ứng dụng"
        "push" -> "Thông báo đẩy"
        "email" -> "Email"
        "sms" -> "Tin nhắn SMS"
        else -> channel ?: "Hệ thống"
    }

    fun notificationKindLabel(kind: String?): String = when (kind?.lowercase()) {
        "appointment_reminder" -> "Nhắc lịch khám"
        "followup_reminder", "follow_up_reminder" -> "Nhắc tái khám"
        "medication_reminder" -> "Nhắc uống thuốc"
        else -> "Thông báo"
    }

    fun routeLabel(route: String?): String = when (route?.lowercase()) {
        "oral" -> "Đường uống"
        "topical" -> "Bôi ngoài da"
        "injection" -> "Tiêm"
        "inhalation" -> "Hít / Xịt"
        null, "" -> "Theo chỉ dẫn"
        else -> route
    }

    fun weekdaysLabel(mask: Int): String {
        if (mask == 127) return "Mỗi ngày"
        val names = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        val selected = names.filterIndexed { idx, _ -> (mask and (1 shl idx)) != 0 }
        return if (selected.isEmpty()) "Mỗi ngày" else selected.joinToString(", ")
    }
}
