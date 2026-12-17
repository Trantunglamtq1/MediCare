package com.medicare.notifications;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicare.bootstrap.MedicareApplication;
import com.medicare.identity.application.port.out.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import java.net.*;
import java.net.http.*;
import java.nio.file.Path;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

class NotificationHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    ObjectMapper mapper = new ObjectMapper();
    String patientToken, otherPatientToken, doctorToken;

    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("notifications.sqlite"),
                        "--logging.level.root=ERROR", "--spring.main.banner-mode=off");
        jdbc = app.getBean(JdbcTemplate.class);
        var accounts = app.getBean(AccountRepository.class);
        var tx = app.getBean(Transactions.class);
        var hash = app.getBean(PasswordHasher.class).hash("Synthetic-password-123");
        tx.required(() -> accounts.create("patient@example.com", "Patient", hash, "patient", now()));
        tx.required(() -> accounts.create("other@example.com", "Other", hash, "patient", now()));
        tx.required(() -> accounts.create("doctor@example.com", "Doctor", hash, "doctor", now()));
        patientToken = login("patient@example.com");
        otherPatientToken = login("other@example.com");
        doctorToken = login("doctor@example.com");
        long patient = user("patient@example.com");
        long other = user("other@example.com");
        long now = now();
        jdbc.update("insert into notifications(user_id,kind,channel,title,body,status,attempts,scheduled_at,read_at,created_at) values(?, 'appointment','in_app','Own one','Body one','pending',0,?,?,?)", patient, now, null, now - 10);
        jdbc.update("insert into notifications(user_id,kind,channel,title,body,status,attempts,scheduled_at,read_at,created_at) values(?, 'medication','in_app','Own two','Body two','sent',0,?,?,?)", patient, now, now - 5, now - 5);
        jdbc.update("insert into notifications(user_id,kind,channel,title,body,status,attempts,scheduled_at,read_at,created_at) values(?, 'appointment','in_app','Other','Other body','sent',0,?,?,?)", other, now, null, now - 1);
    }

    @AfterEach void stop() { if (app != null) app.close(); }

    @Test void managesPreferencesAndOwnDevicesWithoutReturningRawToken() throws Exception {
        JsonNode defaults = json(request("GET", "/api/v1/me/notification-preferences", patientToken), 200);
        assertThat(defaults.get("inAppEnabled").asBoolean()).isTrue();
        assertThat(defaults.get("pushEnabled").asBoolean()).isFalse();
        assertThat(json(request("PATCH", "/api/v1/me/notification-preferences", patientToken,
                Map.of("inAppEnabled", true, "pushEnabled", true, "emailEnabled", false, "smsEnabled", false)), 400)
                .get("code").asText()).isEqualTo("DEVICE_REQUIRED");
        String token = "device-token-123";
        JsonNode device = json(request("POST", "/api/v1/me/devices", patientToken, Map.of("platform", "android", "token", token)), 200);
        assertThat(device.has("token")).isFalse();
        assertThat(device.has("tokenDigest")).isFalse();
        assertThat(json(request("PATCH", "/api/v1/me/notification-preferences", patientToken,
                Map.of("inAppEnabled", true, "pushEnabled", true, "emailEnabled", false, "smsEnabled", false)), 200)
                .get("pushEnabled").asBoolean()).isTrue();
        JsonNode again = json(request("POST", "/api/v1/me/devices", patientToken, Map.of("platform", "android", "token", token)), 200);
        assertThat(again.get("id").asLong()).isEqualTo(device.get("id").asLong());
        assertThat(request("DELETE", "/api/v1/me/devices/999", otherPatientToken).statusCode()).isEqualTo(404);
    }

    @Test void listsOwnNotificationsAndMarksReadIdempotently() throws Exception {
        JsonNode page = json(request("GET", "/api/v1/me/notifications?page=0&size=20", patientToken), 200);
        assertThat(page.get("total").asLong()).isEqualTo(2);
        long id = page.get("items").get(0).get("id").asLong();
        JsonNode read = json(request("PATCH", "/api/v1/me/notifications/" + id + "/read", patientToken), 200);
        assertThat(read.get("readAt").isNumber()).isTrue();
        assertThat(json(request("PATCH", "/api/v1/me/notifications/" + id + "/read", patientToken), 200).get("readAt").asLong()).isEqualTo(read.get("readAt").asLong());
        assertThat(request("PATCH", "/api/v1/me/notifications/3/read", patientToken).statusCode()).isEqualTo(404);
        assertThat(request("GET", "/api/v1/me/notifications", doctorToken).statusCode()).isEqualTo(403);
        assertThat(request("GET", "/api/v1/me/notifications?page=0&size=101", patientToken).statusCode()).isEqualTo(400);
    }

    @Test void notificationIntentDeduplicatesInTheDurableQueue() {
        var repository = app.getBean(com.medicare.notifications.application.port.out.NotificationRepository.class);
        long patient = user("patient@example.com");
        var intent = new com.medicare.notifications.application.model.NotificationIntent(patient, "appointment", "in_app", "Reminder", "Body", "dedup-1", now(), now());
        var first = repository.enqueue(intent).orElseThrow();
        var second = repository.enqueue(intent).orElseThrow();
        assertThat(second.id()).isEqualTo(first.id());
        assertThat(jdbc.queryForObject("select count(*) from notifications where dedup_key='dedup-1'", Integer.class)).isEqualTo(1);
    }

    private long user(String email) { return jdbc.queryForObject("select id from users where email=?", Long.class, email); }
    private JsonNode json(HttpResponse<String> response, int status) throws Exception { assertThat(response.statusCode()).as(response.body()).isEqualTo(status); return mapper.readTree(response.body()); }
    private HttpResponse<String> request(String method, String path, String token) throws Exception { return request(method, path, token, null); }
    private HttpResponse<String> request(String method, String path, String token, Object body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + app.getWebServer().getPort() + path)).header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json");
        var payload = body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body));
        return HttpClient.newHttpClient().send(builder.method(method, payload).build(), HttpResponse.BodyHandlers.ofString());
    }
    private String login(String email) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + app.getWebServer().getPort() + "/api/v1/auth/login"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(Map.of("email", email, "password", "Synthetic-password-123")))).build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return mapper.readTree(response.body()).get("token").asText();
    }
    private long now() { return System.currentTimeMillis() / 1000; }
}
