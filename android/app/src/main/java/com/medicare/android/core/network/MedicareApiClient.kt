package com.medicare.android.core.network

import android.content.Context
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

class ApiException(val status: Int? = null, override val message: String) : RuntimeException(message)

internal fun vietnameseErrorMessage(status: Int?, code: String?): String {
    val normalized = code?.uppercase()
    return when {
        normalized == "INVALID_CREDENTIALS" -> "Email hoặc mật khẩu không đúng."
        normalized == "EMAIL_CONFLICT" -> "Email này đã được đăng ký."
        normalized == "LOGIN_LIMITED" -> "Bạn đã đăng nhập sai quá nhiều lần. Vui lòng thử lại sau."
        normalized == "UNAUTHORIZED" -> "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
        normalized == "FORBIDDEN" -> "Bạn không có quyền thực hiện thao tác này."
        normalized == "INVALID_INPUT" -> "Thông tin nhập vào chưa hợp lệ. Vui lòng kiểm tra lại."
        normalized == "NOT_FOUND" || normalized?.endsWith("_NOT_FOUND") == true -> "Không tìm thấy dữ liệu yêu cầu."
        normalized == "SHIFT_UNAVAILABLE" -> "Khung giờ khám này không còn trống."
        normalized == "IDEMPOTENCY_CONFLICT" -> "Yêu cầu này đã được xử lý trước đó."
        normalized == "INVALID_STATE" -> "Trạng thái hoặc thời điểm hiện tại không cho phép thao tác này (ví dụ: chỉ được huỷ hoặc đổi lịch trước giờ khám tối thiểu 24 giờ)."
        normalized == "MIN_LEAD" -> "Thời gian đặt hoặc đổi lịch chưa đủ sớm theo quy định."
        normalized == "CHANNEL_UNAVAILABLE" -> "Kênh thông báo này hiện chưa sẵn sàng."
        normalized == "DEVICE_REQUIRED" -> "Vui lòng đăng ký thiết bị trước khi bật thông báo đẩy."
        normalized == "ALREADY_PAID" -> "Lịch hẹn này đã được đặt cọc thành công trước đó."
        normalized == "DEPOSIT_EXPIRED" -> "Mã QR đặt cọc đã hết hạn. Vui lòng tạo mã QR mới."
        normalized?.contains("CONFLICT") == true || normalized?.endsWith("_IN_USE") == true || status == 409 -> "Dữ liệu đã thay đổi hoặc bị trùng. Vui lòng tải lại và thử lại."
        status == 401 -> "Email hoặc mật khẩu không đúng, hoặc phiên đăng nhập đã hết hạn."
        status == 403 -> "Bạn không có quyền thực hiện thao tác này."
        status == 404 -> "Không tìm thấy dữ liệu yêu cầu."
        status == 429 -> "Bạn thao tác quá nhiều lần. Vui lòng thử lại sau."
        status == 400 -> "Thông tin gửi lên chưa hợp lệ."
        status == 405 -> "Thao tác này không được hỗ trợ."
        status == 415 -> "Định dạng dữ liệu không được hỗ trợ."
        status != null && status >= 500 -> "Hệ thống đang gặp sự cố. Vui lòng thử lại sau."
        else -> "Không thể hoàn tất yêu cầu. Vui lòng thử lại."
    }
}

class MedicareSessionStore(private val context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "medicare_session",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun token(): String? = preferences.getString("token", null)
    fun save(token: String) = preferences.edit { putString("token", token) }
    fun clear() {
        preferences.edit { clear() }
        context.getSharedPreferences("medicare_registered_devices", Context.MODE_PRIVATE).edit { clear() }
    }
}

class MedicareApiClient(
    private val environment: ApiEnvironment,
    private val sessions: MedicareSessionStore,
    private val onUnauthorized: () -> Unit = {},
) {

    // --- Authentication ---

    suspend fun login(email: String, password: String): ClientIdentity = withContext(Dispatchers.IO) {
        val response = JSONObject(request("/api/v1/auth/login", "POST", JSONObject().put("email", email.trim()).put("password", password)))
        val identity = response.getJSONObject("identity")
        sessions.save(response.getString("token"))
        identity.toIdentity()
    }

    suspend fun register(email: String, fullName: String, password: String): ClientIdentity {
        withContext(Dispatchers.IO) {
            request(
                "/api/v1/auth/register",
                "POST",
                JSONObject().put("email", email.trim()).put("fullName", fullName.trim()).put("password", password),
            )
        }
        return login(email, password)
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        try {
            request("/api/v1/auth/logout", "POST", null)
        } finally {
            sessions.clear()
        }
    }

    suspend fun currentIdentity(): ClientIdentity = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/auth/me", "GET", null)).toIdentity()
    }

    // --- Profile ---

    suspend fun getProfile(): PatientProfileDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/profile", "GET", null)).toProfile()
    }

    suspend fun updateProfile(
        fullName: String,
        birthDate: String?,
        sex: String?,
        phone: String?,
        address: String?,
    ): PatientProfileDto = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("fullName", fullName.trim())
            .put("birthDate", birthDate?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
            .put("phone", phone?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
            .put("address", address?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
        if (!sex.isNullOrBlank()) body.put("sex", sex.trim())
        JSONObject(request("/api/v1/me/profile", "PATCH", body)).toProfile()
    }

    // --- Discovery ---

    suspend fun listSpecialties(q: String = ""): List<SpecialtyDto> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(q, "UTF-8")
        val items = JSONObject(request("/api/v1/specialties?page=0&size=50&q=$encoded", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toSpecialty() }
    }

    suspend fun listClinics(q: String = ""): List<ClinicDto> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(q, "UTF-8")
        val items = JSONObject(request("/api/v1/clinics?page=0&size=50&q=$encoded", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toClinic() }
    }

    suspend fun searchDoctors(q: String = "", specialtyId: Long? = null, clinicId: Long? = null): List<PublicDoctorDto> = withContext(Dispatchers.IO) {
        val params = buildString {
            append("page=0&size=50&q=").append(URLEncoder.encode(q, "UTF-8"))
            if (specialtyId != null) append("&specialtyId=").append(specialtyId)
            if (clinicId != null) append("&clinicId=").append(clinicId)
        }
        val items = JSONObject(request("/api/v1/doctors?$params", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toPublicDoctor() }
    }

    suspend fun getDoctor(id: Long): PublicDoctorDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/doctors/$id", "GET", null)).toPublicDoctor()
    }

    // --- Booking & Appointments ---

    suspend fun listDoctorAvailability(doctorId: Long, fromEpochSec: Long, toEpochSec: Long): List<AvailabilitySlotDto> = withContext(Dispatchers.IO) {
        val array = JSONArray(request("/api/v1/doctors/$doctorId/availability?from=$fromEpochSec&to=$toEpochSec", "GET", null))
        array.mapObjects { it.toAvailability() }
    }

    suspend fun bookAppointment(shiftId: Long, startsAt: Long, endsAt: Long, reason: String?): AppointmentDto = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("shiftId", shiftId)
            .put("startsAt", startsAt)
            .put("endsAt", endsAt)
            .put("reason", reason?.trim().orEmpty())
        val raw = requestWithHeaders(
            "/api/v1/me/appointments",
            "POST",
            body,
            mapOf("Idempotency-Key" to UUID.randomUUID().toString()),
        )
        JSONObject(raw).toAppointment()
    }

    suspend fun listAppointments(page: Int = 0, size: Int = 50): List<AppointmentDto> = withContext(Dispatchers.IO) {
        JSONArray(request("/api/v1/me/appointments?page=$page&size=$size", "GET", null)).mapObjects { it.toAppointment() }
    }

    suspend fun getAppointment(id: Long): AppointmentDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/appointments/$id", "GET", null)).toAppointment()
    }

    suspend fun cancelAppointment(id: Long, version: Long) = withContext(Dispatchers.IO) {
        request(
            "/api/v1/me/appointments/$id/cancel",
            "POST",
            JSONObject().put("version", version).put("shiftId", 0).put("newStartsAt", 0).put("newEndsAt", 0),
        )
    }

    suspend fun rescheduleAppointment(id: Long, version: Long, shiftId: Long, newStartsAt: Long, newEndsAt: Long) = withContext(Dispatchers.IO) {
        request(
            "/api/v1/me/appointments/$id/reschedule",
            "PATCH",
            JSONObject()
                .put("version", version)
                .put("shiftId", shiftId)
                .put("newStartsAt", newStartsAt)
                .put("newEndsAt", newEndsAt),
        )
    }

    // --- Visits ---

    suspend fun listVisits(status: String? = null): List<VisitDto> = withContext(Dispatchers.IO) {
        val suffix = if (status.isNullOrBlank()) "" else "&status=${URLEncoder.encode(status, "UTF-8")}"
        val items = JSONObject(request("/api/v1/me/visits?page=0&size=50$suffix", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toVisit() }
    }

    suspend fun getVisit(id: Long): VisitDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/visits/$id", "GET", null)).toVisit()
    }

    // --- Medical Results & Follow-Ups ---

    suspend fun listMedicalRecords(): List<MedicalRecordDto> = withContext(Dispatchers.IO) {
        val items = JSONObject(request("/api/v1/me/medical-records?page=0&size=50", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toMedicalRecord() }
    }

    suspend fun getMedicalRecord(id: Long): MedicalRecordDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/medical-records/$id", "GET", null)).toMedicalRecord()
    }

    suspend fun listPrescriptions(): List<PrescriptionDto> = withContext(Dispatchers.IO) {
        val items = JSONObject(request("/api/v1/me/prescriptions?page=0&size=50", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toPrescription() }
    }

    suspend fun getPrescription(id: Long): PrescriptionDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/prescriptions/$id", "GET", null)).toPrescription()
    }

    suspend fun listFollowUps(): List<FollowUpOrderDto> = withContext(Dispatchers.IO) {
        JSONArray(request("/api/v1/me/follow-ups?limit=50&offset=0", "GET", null)).mapObjects { it.toFollowUp() }
    }

    // --- Health Metrics ---

    suspend fun listHealthMetrics(metricType: String? = null): List<HealthMetricDto> = withContext(Dispatchers.IO) {
        val suffix = if (metricType.isNullOrBlank()) "" else "&metricType=${URLEncoder.encode(metricType, "UTF-8")}"
        val items = JSONObject(request("/api/v1/me/health-metrics?page=0&size=50$suffix", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toHealthMetric() }
    }

    suspend fun createHealthMetric(
        metricType: String,
        valuePrimary: Double,
        valueSecondary: Double?,
        unit: String,
        measuredAt: Long,
        note: String?,
    ): HealthMetricDto = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("metricType", metricType)
            .put("valuePrimary", valuePrimary)
            .put("valueSecondary", valueSecondary ?: JSONObject.NULL)
            .put("unit", unit)
            .put("measuredAt", measuredAt)
            .put("note", note?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
        JSONObject(request("/api/v1/me/health-metrics", "POST", body)).toHealthMetric()
    }

    suspend fun updateHealthMetric(
        id: Long,
        version: Long,
        metricType: String,
        valuePrimary: Double,
        valueSecondary: Double?,
        unit: String,
        measuredAt: Long,
        note: String?,
    ): HealthMetricDto = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("metricType", metricType)
            .put("valuePrimary", valuePrimary)
            .put("valueSecondary", valueSecondary ?: JSONObject.NULL)
            .put("unit", unit)
            .put("measuredAt", measuredAt)
            .put("note", note?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
            .put("version", version)
        JSONObject(request("/api/v1/me/health-metrics/$id", "PATCH", body)).toHealthMetric()
    }

    suspend fun hideHealthMetric(id: Long) = withContext(Dispatchers.IO) {
        request("/api/v1/me/health-metrics/$id", "DELETE", null)
    }

    // --- Appointment Reminders ---

    suspend fun getAppointmentReminderSettings(): AppointmentReminderSettingsDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/reminder-settings/appointments", "GET", null)).toAppointmentReminderSettings()
    }

    suspend fun updateAppointmentReminderSettings(enabled: Boolean, timezone: String, leadMinutes: Int): AppointmentReminderSettingsDto = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("enabled", enabled)
            .put("timezone", timezone.trim().ifBlank { "Asia/Ho_Chi_Minh" })
            .put("leadMinutes", leadMinutes)
        JSONObject(request("/api/v1/me/reminder-settings/appointments", "PUT", body)).toAppointmentReminderSettings()
    }

    suspend fun listAppointmentReminders(): List<AppointmentReminderDto> = withContext(Dispatchers.IO) {
        val items = JSONObject(request("/api/v1/me/appointment-reminders?page=0&size=50", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toAppointmentReminder() }
    }

    // --- Medication Reminders ---

    suspend fun listMedicationReminders(): List<MedicationReminderPlanDto> = withContext(Dispatchers.IO) {
        val items = JSONObject(request("/api/v1/me/medication-reminders?page=0&size=50", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toMedicationReminderPlan() }
    }

    suspend fun createMedicationReminder(
        medicationId: Long,
        prescriptionItemId: Long?,
        doseText: String,
        startsOn: String,
        endsOn: String?,
        timezone: String,
        times: List<ReminderTimeDto>,
    ): MedicationReminderPlanDto = withContext(Dispatchers.IO) {
        val timeArray = JSONArray().apply {
            times.forEach { put(JSONObject().put("localTime", it.localTime).put("weekdaysMask", it.weekdaysMask)) }
        }
        val body = JSONObject()
            .put("medicationId", medicationId)
            .put("prescriptionItemId", prescriptionItemId ?: JSONObject.NULL)
            .put("doseText", doseText.trim())
            .put("startsOn", startsOn.trim())
            .put("endsOn", endsOn?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
            .put("timezone", timezone.trim().ifBlank { "Asia/Ho_Chi_Minh" })
            .put("times", timeArray)
        JSONObject(request("/api/v1/me/medication-reminders", "POST", body)).toMedicationReminderPlan()
    }

    suspend fun updateMedicationReminder(
        id: Long,
        startsOn: String?,
        endsOn: String?,
        timezone: String?,
        times: List<ReminderTimeDto>?,
        status: String?,
    ): MedicationReminderPlanDto = withContext(Dispatchers.IO) {
        val body = JSONObject()
        if (!startsOn.isNullOrBlank()) body.put("startsOn", startsOn.trim())
        if (!endsOn.isNullOrBlank()) body.put("endsOn", endsOn.trim())
        if (!timezone.isNullOrBlank()) body.put("timezone", timezone.trim())
        if (!status.isNullOrBlank()) body.put("status", status)
        if (!times.isNullOrEmpty()) {
            val arr = JSONArray()
            times.forEach { arr.put(JSONObject().put("localTime", it.localTime).put("weekdaysMask", it.weekdaysMask)) }
            body.put("times", arr)
        }
        JSONObject(request("/api/v1/me/medication-reminders/$id", "PATCH", body)).toMedicationReminderPlan()
    }

    suspend fun stopMedicationReminder(id: Long) = withContext(Dispatchers.IO) {
        request("/api/v1/me/medication-reminders/$id", "DELETE", null)
    }

    suspend fun recordMedicationIntake(id: Long, status: String, scheduledAt: Long = System.currentTimeMillis() / 1000): MedicationIntakeDto = withContext(Dispatchers.IO) {
        val body = JSONObject().put("scheduledAt", scheduledAt).put("status", status)
        JSONObject(request("/api/v1/me/medication-reminders/$id/intakes", "POST", body)).toMedicationIntake()
    }

    suspend fun listMedicationIntakes(planId: Long): List<MedicationIntakeDto> = withContext(Dispatchers.IO) {
        val items = JSONObject(request("/api/v1/me/medication-reminders/$planId/intakes?page=0&size=50", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toMedicationIntake() }
    }

    // --- Notifications & Devices ---

    suspend fun listNotifications(): List<NotificationDto> = withContext(Dispatchers.IO) {
        val items = JSONObject(request("/api/v1/me/notifications?page=0&size=50", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toNotification() }
    }

    suspend fun markNotificationRead(id: Long): NotificationDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/notifications/$id/read", "PATCH", null)).toNotification()
    }

    suspend fun getNotificationPreferences(): NotificationPreferencesDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/notification-preferences", "GET", null)).toNotificationPreferences()
    }

    suspend fun updateNotificationPreferences(
        inAppEnabled: Boolean,
        pushEnabled: Boolean,
        emailEnabled: Boolean,
        smsEnabled: Boolean,
    ): NotificationPreferencesDto = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("inAppEnabled", inAppEnabled)
            .put("pushEnabled", pushEnabled)
            .put("emailEnabled", emailEnabled)
            .put("smsEnabled", smsEnabled)
        JSONObject(request("/api/v1/me/notification-preferences", "PATCH", body)).toNotificationPreferences()
    }

    suspend fun registerDevice(platform: String, token: String): NotificationDeviceDto = withContext(Dispatchers.IO) {
        val body = JSONObject().put("platform", platform).put("token", token.trim())
        JSONObject(request("/api/v1/me/devices", "POST", body)).toNotificationDevice()
    }

    suspend fun revokeDevice(id: Long) = withContext(Dispatchers.IO) {
        request("/api/v1/me/devices/$id", "DELETE", null)
    }

    // --- Deposits & VietQR ---

    suspend fun getDepositSettings(): DepositSettingsDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/deposit-settings", "GET", null)).toDepositSettings()
    }

    suspend fun createAppointmentDeposit(appointmentId: Long, amountMinor: Long? = null): DepositDto = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            if (amountMinor != null) put("amountMinor", amountMinor)
        }
        val raw = requestWithHeaders(
            "/api/v1/me/appointments/$appointmentId/deposit",
            "POST",
            body,
            mapOf("Idempotency-Key" to "dep-${UUID.randomUUID()}"),
        )
        JSONObject(raw).toDeposit()
    }

    suspend fun listDeposits(status: String? = null): List<DepositDto> = withContext(Dispatchers.IO) {
        val suffix = if (status.isNullOrBlank()) "" else "&status=${URLEncoder.encode(status, "UTF-8")}"
        val items = JSONObject(request("/api/v1/me/deposits?page=0&size=50$suffix", "GET", null)).optJSONArray("items") ?: JSONArray()
        items.mapObjects { it.toDeposit() }
    }

    suspend fun getDeposit(id: Long): DepositDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/deposits/$id", "GET", null)).toDeposit()
    }

    suspend fun confirmDepositSandbox(id: Long, version: Long): DepositDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/deposits/$id/confirm-sandbox", "POST", JSONObject().put("version", version))).toDeposit()
    }

    suspend fun cancelDeposit(id: Long, version: Long): DepositDto = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/me/deposits/$id/cancel", "POST", JSONObject().put("version", version))).toDeposit()
    }

    // --- HTTP transport ---

    private fun request(path: String, method: String, body: JSONObject?): String =
        requestWithHeaders(path, method, body, emptyMap())

    private fun requestWithHeaders(path: String, method: String, body: JSONObject?, extraHeaders: Map<String, String>): String {
        val requiresBody = method in setOf("POST", "PUT", "PATCH")
        val payloadBytes = body?.toString()?.toByteArray(Charsets.UTF_8)
        val connection = (URL(environment.baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            sessions.token()?.let { setRequestProperty("Authorization", "Bearer $it") }
            extraHeaders.forEach { (key, value) -> setRequestProperty(key, value) }
            if (payloadBytes != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setFixedLengthStreamingMode(payloadBytes.size)
            } else if (requiresBody) {
                doOutput = true
                setFixedLengthStreamingMode(0)
            }
        }
        try {
            if (payloadBytes != null) {
                connection.outputStream.use { output -> output.write(payloadBytes) }
            } else if (requiresBody) {
                connection.outputStream.use { /* send empty request body for POST/PUT/PATCH */ }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val content = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                if (status == 401 && !path.startsWith("/api/v1/auth/login") && !path.startsWith("/api/v1/auth/register")) {
                    sessions.clear()
                    onUnauthorized()
                }
                val code = runCatching { JSONObject(content).optString("code") }.getOrDefault("").ifBlank { null }
                throw ApiException(status, vietnameseErrorMessage(status, code))
            }
            return content
        } catch (error: ApiException) {
            throw error
        } catch (_: Exception) {
            throw ApiException(message = "Không thể kết nối tới máy chủ MediCare. Vui lòng kiểm tra kết nối mạng và thử lại.")
        } finally {
            connection.disconnect()
        }
    }
}

// --- JSON Mappers ---

private fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
    (0 until length()).map { transform(getJSONObject(it)) }

private fun JSONObject.optNullableString(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }

private fun JSONObject.optNullableLong(key: String): Long? =
    if (!has(key) || isNull(key)) null else optLong(key)

private fun JSONObject.optLongList(key: String): List<Long> {
    val arr = optJSONArray(key) ?: return emptyList()
    return (0 until arr.length()).map { arr.optLong(it) }
}

private fun JSONObject.toIdentity() = ClientIdentity(
    id = optLong("id"),
    email = optString("email"),
    fullName = optString("fullName"),
    roles = optJSONArray("roles")?.let { array -> (0 until array.length()).map { array.getString(it) }.toSet() } ?: emptySet(),
)

private fun JSONObject.toProfile() = PatientProfileDto(
    accountId = optLong("accountId"),
    patientId = optLong("patientId"),
    patientCode = optString("patientCode"),
    email = optString("email"),
    fullName = optString("fullName"),
    birthDate = optNullableString("birthDate"),
    sex = optNullableString("sex"),
    phone = optNullableString("phone"),
    address = optNullableString("address"),
)

private fun JSONObject.toSpecialty() = SpecialtyDto(
    id = optLong("id"),
    code = optString("code"),
    name = optString("name"),
)

private fun JSONObject.toClinic() = ClinicDto(
    id = optLong("id"),
    code = optString("code"),
    name = optString("name"),
    address = optNullableString("address"),
    timezone = optString("timezone", "Asia/Ho_Chi_Minh"),
)

private fun JSONObject.toPublicDoctor() = PublicDoctorDto(
    id = optLong("id"),
    fullName = optString("fullName"),
    licenseNumber = optString("licenseNumber"),
    biography = optNullableString("biography"),
    specialtyIds = optLongList("specialtyIds"),
    clinicIds = optLongList("clinicIds"),
)

private fun JSONObject.toAvailability() = AvailabilitySlotDto(
    id = optLong("id"),
    clinicId = optLong("clinicId"),
    doctorId = optLong("doctorId"),
    doctorName = optString("doctorName"),
    startsAt = optLong("startsAt"),
    endsAt = optLong("endsAt"),
)

private fun JSONObject.toAppointment() = AppointmentDto(
    id = optLong("id"),
    code = optString("code"),
    patientId = optLong("patientId"),
    shiftId = optLong("shiftId"),
    clinicId = optLong("clinicId"),
    doctorId = optLong("doctorId"),
    startsAt = optLong("startsAt"),
    endsAt = optLong("endsAt"),
    status = optString("status"),
    reason = optNullableString("reason"),
    version = optLong("version"),
)

private fun JSONObject.toVisit() = VisitDto(
    id = optLong("id"),
    code = optString("code"),
    encounterId = optLong("encounterId"),
    doctorId = optLong("doctorId"),
    doctorName = optString("doctorName"),
    clinicId = optLong("clinicId"),
    clinicName = optString("clinicName"),
    startsAt = optLong("startsAt"),
    endsAt = optLong("endsAt"),
    status = optString("status"),
    recordStatus = optNullableString("recordStatus"),
)

private fun JSONObject.toMedicalRecord() = MedicalRecordDto(
    id = optLong("id"),
    appointmentId = optLong("appointmentId"),
    doctorId = optLong("doctorId"),
    status = optString("status"),
    chiefComplaint = optNullableString("chiefComplaint") ?: "",
    examinationNotes = optNullableString("examinationNotes"),
    treatmentNotes = optNullableString("treatmentNotes"),
    diagnosisNotes = optNullableString("diagnosisNotes"),
    observationsNotes = optNullableString("observationsNotes"),
    createdAt = optLong("createdAt"),
)

private fun JSONObject.toPrescriptionItem() = PrescriptionItemDto(
    id = optLong("id"),
    medicationId = optLong("medicationId"),
    medicationCode = optString("medicationCode"),
    medicationName = optString("medicationName"),
    doseText = optString("doseText"),
    route = optNullableString("route"),
    frequencyText = optNullableString("frequencyText"),
    durationDays = optInt("durationDays"),
    quantity = optLong("quantity"),
    instructions = optNullableString("instructions"),
)

private fun JSONObject.toPrescription() = PrescriptionDto(
    id = optLong("id"),
    code = optString("code"),
    encounterId = optLong("encounterId"),
    status = optString("status"),
    notes = optNullableString("notes"),
    createdAt = optLong("createdAt"),
    items = (optJSONArray("items") ?: JSONArray()).mapObjects { it.toPrescriptionItem() },
)

private fun JSONObject.toFollowUp() = FollowUpOrderDto(
    id = optLong("id"),
    code = optString("code"),
    encounterId = optLong("encounterId"),
    patientId = optLong("patientId"),
    doctorId = optLong("doctorId"),
    startsAt = optLong("startsAt"),
    endsAt = optLong("endsAt"),
    notes = optNullableString("notes"),
    createdAt = optLong("createdAt"),
)

private fun JSONObject.toHealthMetric() = HealthMetricDto(
    id = optLong("id"),
    metricType = optString("metricType"),
    valuePrimary = optString("valuePrimary"),
    valueSecondary = optNullableString("valueSecondary"),
    unit = optString("unit"),
    measuredAt = optLong("measuredAt"),
    note = optNullableString("note"),
    version = optLong("version"),
    visible = optBoolean("visible", true),
)

private fun JSONObject.toAppointmentReminderSettings() = AppointmentReminderSettingsDto(
    enabled = optBoolean("enabled"),
    timezone = optString("timezone", "Asia/Ho_Chi_Minh"),
    leadMinutes = optInt("leadMinutes", 60),
    updatedAt = optLong("updatedAt"),
)

private fun JSONObject.toAppointmentReminder() = AppointmentReminderDto(
    id = optLong("id"),
    sourceType = optString("sourceType"),
    sourceId = optLong("sourceId"),
    sourceStartsAt = optLong("sourceStartsAt"),
    reminderAt = optLong("reminderAt"),
    timezone = optString("timezone", "Asia/Ho_Chi_Minh"),
    leadMinutes = optInt("leadMinutes"),
    status = optString("status"),
    notificationId = optNullableLong("notificationId"),
)

private fun JSONObject.toMedicationReminderPlan() = MedicationReminderPlanDto(
    id = optLong("id"),
    medicationId = optLong("medicationId"),
    prescriptionItemId = optNullableLong("prescriptionItemId"),
    medicationCode = optString("medicationCode"),
    medicationName = optString("medicationName"),
    doseText = optString("doseText"),
    startsOn = optString("startsOn"),
    endsOn = optNullableString("endsOn"),
    timezone = optString("timezone", "Asia/Ho_Chi_Minh"),
    status = optString("status"),
    times = (optJSONArray("times") ?: JSONArray()).mapObjects {
        ReminderTimeDto(it.optString("localTime"), it.optInt("weekdaysMask", 127))
    },
)

private fun JSONObject.toMedicationIntake() = MedicationIntakeDto(
    id = optLong("id"),
    planId = optLong("planId"),
    scheduledAt = optLong("scheduledAt"),
    status = optString("status"),
    takenAt = optNullableLong("takenAt"),
    doseSnapshot = optString("doseSnapshot"),
    recordedBy = optLong("recordedBy"),
    createdAt = optLong("createdAt"),
)

private fun JSONObject.toNotification() = NotificationDto(
    id = optLong("id"),
    kind = optString("kind"),
    channel = optString("channel"),
    title = optString("title"),
    body = optString("body"),
    status = optString("status"),
    attempts = optInt("attempts"),
    scheduledAt = optLong("scheduledAt"),
    sentAt = optNullableLong("sentAt"),
    readAt = optNullableLong("readAt"),
    createdAt = optLong("createdAt"),
)

private fun JSONObject.toNotificationPreferences() = NotificationPreferencesDto(
    inAppEnabled = optBoolean("inAppEnabled"),
    pushEnabled = optBoolean("pushEnabled"),
    emailEnabled = optBoolean("emailEnabled"),
    smsEnabled = optBoolean("smsEnabled"),
    updatedAt = optLong("updatedAt"),
)

private fun JSONObject.toNotificationDevice() = NotificationDeviceDto(
    id = optLong("id"),
    platform = optString("platform"),
    active = optBoolean("active", true),
    createdAt = optLong("createdAt"),
    lastSeenAt = optLong("lastSeenAt"),
)

private fun JSONObject.toDepositSettings() = DepositSettingsDto(
    defaultAmountMinor = optLong("defaultAmountMinor", 100_000L),
    currency = optString("currency", "VND"),
    expiryMinutes = optInt("expiryMinutes", 15),
    bankBin = optString("bankBin"),
    bankName = optString("bankName"),
    accountNumber = optString("accountNumber"),
    accountHolder = optString("accountHolder"),
    updatedAt = optLong("updatedAt"),
)

private fun JSONObject.toDeposit() = DepositDto(
    id = optLong("id"),
    code = optString("code"),
    appointmentId = optLong("appointmentId"),
    appointmentCode = optString("appointmentCode"),
    patientId = optLong("patientId"),
    patientName = optString("patientName"),
    amountMinor = optLong("amountMinor"),
    currency = optString("currency", "VND"),
    status = optString("status"),
    provider = optString("provider"),
    bankBin = optString("bankBin"),
    bankName = optString("bankName"),
    accountNumber = optString("accountNumber"),
    accountHolder = optString("accountHolder"),
    transferContent = optString("transferContent"),
    qrPayload = optString("qrPayload"),
    providerReference = optNullableString("providerReference"),
    refundReason = optNullableString("refundReason"),
    version = optLong("version"),
    expiresAt = optLong("expiresAt"),
    paidAt = optNullableLong("paidAt"),
    refundedAt = optNullableLong("refundedAt"),
    createdAt = optLong("createdAt"),
)
