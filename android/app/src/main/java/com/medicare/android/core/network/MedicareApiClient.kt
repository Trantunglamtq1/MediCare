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

data class ClientIdentity(val id: Long, val email: String, val fullName: String, val roles: Set<String>)

class ApiException(val status: Int? = null, override val message: String) : RuntimeException(message)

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

    suspend fun getRows(path: String): List<Map<String, String>> = withContext(Dispatchers.IO) {
        val content = request(path, "GET", null)
        val response = if (content.trimStart().startsWith("[")) null else JSONObject(content)
        val items = if (response == null) JSONArray(content) else response.optJSONArray("items") ?: if (response.has("id") || response.has("email")) JSONArray().put(response) else response.optJSONArray("data") ?: JSONArray()
        (0 until items.length()).map { index ->
            val item = items.getJSONObject(index)
            item.keys().asSequence().associateWith { key -> item.optString(key, "—") }
        }
    }

    private fun request(path: String, method: String, body: JSONObject?): String {
        val connection = (URL(environment.baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            sessions.token()?.let { setRequestProperty("Authorization", "Bearer $it") }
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
                val message = runCatching { JSONObject(content).optString("code") }.getOrDefault("").ifBlank { "Request failed with HTTP $status" }
                throw ApiException(status, message)
            }
            return content
        } catch (error: ApiException) {
            throw error
        } catch (error: Exception) {
            throw ApiException(message = error.message ?: "Không thể kết nối backend")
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
