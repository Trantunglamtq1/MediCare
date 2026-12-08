package com.medicare.android.core.network

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class ClientIdentity(val id: Long, val email: String, val fullName: String, val roles: Set<String>)

class ApiException(val status: Int? = null, override val message: String) : RuntimeException(message)

private fun vietnameseErrorMessage(status: Int?, code: String?): String {
    val normalized = code?.uppercase()
    return when {
        normalized == "INVALID_CREDENTIALS" -> "Email hoặc mật khẩu không đúng."
        normalized == "EMAIL_CONFLICT" -> "Email này đã được đăng ký."
        normalized == "LOGIN_LIMITED" -> "Bạn đã đăng nhập sai quá nhiều lần. Vui lòng thử lại sau."
        normalized == "UNAUTHORIZED" -> "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
        normalized == "FORBIDDEN" -> "Bạn không có quyền thực hiện thao tác này."
        normalized == "INVALID_INPUT" -> "Thông tin nhập vào chưa hợp lệ."
        normalized == "NOT_FOUND" || normalized?.endsWith("_NOT_FOUND") == true -> "Không tìm thấy dữ liệu yêu cầu."
        normalized?.contains("CONFLICT") == true || normalized?.endsWith("_IN_USE") == true || status == 409 -> "Dữ liệu đã thay đổi hoặc bị trùng. Vui lòng tải lại và thử lại."
        normalized == "SHIFT_UNAVAILABLE" -> "Khung giờ này không còn khả dụng."
        normalized == "IDEMPOTENCY_CONFLICT" -> "Yêu cầu này đã được xử lý trước đó."
        normalized == "INVALID_STATE" -> "Trạng thái hiện tại không cho phép thao tác này."
        normalized == "MIN_LEAD" -> "Thời gian đặt lịch chưa đủ sớm."
        normalized == "CHANNEL_UNAVAILABLE" -> "Kênh thông báo này hiện chưa khả dụng."
        normalized == "DEVICE_REQUIRED" -> "Cần đăng ký thiết bị trước khi bật thông báo."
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

class MedicareSessionStore(context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "medicare_session",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun token(): String? = preferences.getString("token", null)
    fun save(token: String) = preferences.edit().putString("token", token).apply()
    fun clear() = preferences.edit().clear().apply()
}

class MedicareApiClient(private val environment: ApiEnvironment, private val sessions: MedicareSessionStore) {
    suspend fun login(email: String, password: String): ClientIdentity = withContext(Dispatchers.IO) {
        val response = JSONObject(request("/api/v1/auth/login", "POST", JSONObject().put("email", email).put("password", password)))
        val identity = response.getJSONObject("identity")
        sessions.save(response.getString("token"))
        identity.toIdentity()
    }

    suspend fun register(email: String, fullName: String, password: String): ClientIdentity {
        request("/api/v1/auth/register", "POST", JSONObject().put("email", email).put("fullName", fullName).put("password", password))
        return login(email, password)
    }

    suspend fun logout() {
        try { request("/api/v1/auth/logout", "POST", null) } finally { sessions.clear() }
    }

    suspend fun currentIdentity(): ClientIdentity = withContext(Dispatchers.IO) {
        JSONObject(request("/api/v1/auth/me", "GET", null)).toIdentity()
    }

    suspend fun healthMetrics(): List<HealthMetricDto> = withContext(Dispatchers.IO) {
        val response = JSONObject(request("/api/v1/me/health-metrics?page=0&size=50", "GET", null))
        val items = response.optJSONArray("items") ?: JSONArray()
        (0 until items.length()).map { items.getJSONObject(it).toHealthMetric() }
    }

    suspend fun createWeight(value: Double, note: String?) = withContext(Dispatchers.IO) {
        request("/api/v1/me/health-metrics", "POST", JSONObject()
            .put("metricType", "weight")
            .put("valuePrimary", value)
            .put("unit", "kg")
            .put("measuredAt", System.currentTimeMillis() / 1000)
            .put("note", note ?: JSONObject.NULL))
    }

    suspend fun updateProfile(fullName: String, birthDate: String, sex: String, phone: String, address: String) = withContext(Dispatchers.IO) {
        request("/api/v1/me/profile", "PATCH", JSONObject().put("fullName", fullName).put("birthDate", birthDate).put("sex", sex).put("phone", phone).put("address", address))
    }

    suspend fun bookAppointment(shiftId: Long, startsAt: Long, endsAt: Long, reason: String?) = withContext(Dispatchers.IO) {
        requestWithHeaders("/api/v1/me/appointments", "POST", JSONObject().put("shiftId", shiftId).put("startsAt", startsAt).put("endsAt", endsAt).put("reason", reason ?: ""), mapOf("Idempotency-Key" to UUID.randomUUID().toString()))
    }

    suspend fun cancelAppointment(id: Long, version: Long) = withContext(Dispatchers.IO) {
        request("/api/v1/me/appointments/$id/cancel", "POST", JSONObject().put("version", version).put("shiftId", 0).put("newStartsAt", 0).put("newEndsAt", 0))
    }

    suspend fun updateAppointmentReminderSettings(enabled: Boolean, timezone: String, leadMinutes: Int) = withContext(Dispatchers.IO) {
        request("/api/v1/me/reminder-settings/appointments", "PUT", JSONObject().put("enabled", enabled).put("timezone", timezone).put("leadMinutes", leadMinutes))
    }

    suspend fun createMedicationReminder(medicationId: Long, doseText: String, startsOn: String, localTime: String) = withContext(Dispatchers.IO) {
        request("/api/v1/me/medication-reminders", "POST", JSONObject().put("medicationId", medicationId).put("doseText", doseText).put("startsOn", startsOn).put("timezone", "Asia/Ho_Chi_Minh").put("times", JSONArray().put(JSONObject().put("localTime", localTime).put("weekdaysMask", 127))))
    }

    suspend fun stopMedicationReminder(id: Long) = withContext(Dispatchers.IO) { request("/api/v1/me/medication-reminders/$id", "DELETE", null) }

    suspend fun recordMedicationIntake(id: Long, scheduledAt: Long = System.currentTimeMillis() / 1000) = withContext(Dispatchers.IO) {
        request("/api/v1/me/medication-reminders/$id/intakes", "POST", JSONObject().put("scheduledAt", scheduledAt).put("status", "taken"))
    }

    suspend fun markNotificationRead(id: Long) = withContext(Dispatchers.IO) { request("/api/v1/me/notifications/$id/read", "PATCH", null) }

    suspend fun getRows(path: String): List<Map<String, String>> = withContext(Dispatchers.IO) {
        val content = request(path, "GET", null)
        val response = if (content.trimStart().startsWith("[")) null else JSONObject(content)
        val items = if (response == null) JSONArray(content) else response.optJSONArray("items") ?: if (response.has("id") || response.has("email")) JSONArray().put(response) else response.optJSONArray("data") ?: JSONArray()
        (0 until items.length()).map { index ->
            val item = items.getJSONObject(index)
            item.keys().asSequence().associateWith { key -> item.optString(key, "—") }
        }
    }

    private fun request(path: String, method: String, body: JSONObject?): String = requestWithHeaders(path, method, body, emptyMap())

    private fun requestWithHeaders(path: String, method: String, body: JSONObject?, extraHeaders: Map<String, String>): String {
        val connection = (URL(environment.baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            sessions.token()?.let { setRequestProperty("Authorization", "Bearer $it") }
            extraHeaders.forEach { (key, value) -> setRequestProperty(key, value) }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        try {
            body?.let { connection.outputStream.use { output -> output.write(it.toString().toByteArray()) } }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val content = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                if (status == 401) sessions.clear()
                val code = runCatching { JSONObject(content).optString("code") }.getOrDefault("").ifBlank { null }
                throw ApiException(status, vietnameseErrorMessage(status, code))
            }
            return content
        } catch (error: ApiException) {
            throw error
        } catch (error: Exception) {
            throw ApiException(message = "Không thể kết nối tới backend. Vui lòng kiểm tra mạng và thử lại.")
        } finally {
            connection.disconnect()
        }
    }
}

data class HealthMetricDto(val type: String, val primary: String, val secondary: String?, val measuredAt: Long)

private fun JSONObject.toIdentity() = ClientIdentity(
    id = optLong("id"),
    email = optString("email"),
    fullName = optString("fullName"),
    roles = optJSONArray("roles")?.let { array -> (0 until array.length()).map { array.getString(it) }.toSet() } ?: emptySet(),
)

private fun JSONObject.toHealthMetric() = HealthMetricDto(
    type = optString("metricType"),
    primary = optString("valuePrimary"),
    secondary = if (isNull("valueSecondary")) null else optString("valueSecondary"),
    measuredAt = optLong("measuredAt"),
)
