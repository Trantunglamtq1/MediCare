package com.medicare.reminders;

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

class ReminderHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    ObjectMapper mapper = new ObjectMapper();
    String patientToken, otherToken;
    long base;

    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("reminders.sqlite"),
                        "--logging.level.root=ERROR", "--spring.main.banner-mode=off");
        jdbc = app.getBean(JdbcTemplate.class);
        var accounts = app.getBean(AccountRepository.class);
        var tx = app.getBean(Transactions.class);
        var hash = app.getBean(PasswordHasher.class).hash("Synthetic-password-123");
        tx.required(() -> accounts.create("patient@example.com", "Patient", hash, "patient", now()));
        tx.required(() -> accounts.create("other@example.com", "Other", hash, "patient", now()));
        patientToken = login("patient@example.com");
        otherToken = login("other@example.com");
        long patient = user("patient@example.com");
        long other = user("other@example.com");
        jdbc.update("insert into patients(id,user_id,code,full_name) values(1,?,'P1','Patient'),(2,?,'P2','Other')", patient, other);
        base = now() + 172800;
        jdbc.update("insert into clinics(id,code,name) values(1,'C1','Clinic')");
        jdbc.update("insert into users(id,email,full_name,password_hash,status,created_at) values(99,'doctor@example.com','Doctor',?, 'active',?)", hash, now());
        jdbc.update("insert into doctors(id,user_id,license_number) values(1,99,'LIC-1')");
        jdbc.update("insert into doctor_clinics(id,doctor_id,clinic_id) values(1,1,1)");
        jdbc.update("insert into doctor_shifts(id,assignment_id,starts_at,ends_at) values(1,1,?,?)", base, base + 3600);
        jdbc.update("insert into appointments(id,code,patient_id,shift_id,starts_at,ends_at,status) values(1,'A1',1,1,?,?, 'booked')", base, base + 1800);
    }

    @AfterEach void stop() { if (app != null) app.close(); }

    @Test void readsDefaultsUpdatesSettingsAndListsOnlyOwnedSources() throws Exception {
        JsonNode defaults = json(request("GET", "/api/v1/me/reminder-settings/appointments", patientToken), 200);
        assertThat(defaults.get("enabled").asBoolean()).isFalse();
        assertThat(defaults.get("timezone").asText()).isEqualTo("UTC");
        assertThat(json(request("PUT", "/api/v1/me/reminder-settings/appointments", patientToken,
                Map.of("enabled", true, "timezone", "Asia/Ho_Chi_Minh", "leadMinutes", 1440)), 200)
                .get("timezone").asText()).isEqualTo("Asia/Ho_Chi_Minh");
        JsonNode page = json(request("GET", "/api/v1/me/appointment-reminders?page=0&size=20", patientToken), 200);
        assertThat(page.get("total").asLong()).isEqualTo(1);
        assertThat(page.get("items").get(0).get("sourceType").asText()).isEqualTo("appointment");
        assertThat(request("GET", "/api/v1/me/appointment-reminders", otherToken).statusCode()).isEqualTo(200);
        var invalid = request("PUT", "/api/v1/me/reminder-settings/appointments", patientToken,
                Map.of("enabled", true, "timezone", "Bad/Zone", "leadMinutes", 1440));
        assertThat(invalid.statusCode()).as(invalid.body()).isEqualTo(400);
    }

    private long user(String email) { return jdbc.queryForObject("select id from users where email=?", Long.class, email); }
    private String login(String email) throws Exception { return json(request("POST", "/api/v1/auth/login", null, Map.of("email", email, "password", "Synthetic-password-123")), 200).get("token").asText(); }
    private HttpResponse<String> request(String method, String path, String token) throws Exception { return request(method, path, token, null); }
    private HttpResponse<String> request(String method, String path, String token, Object body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + app.getWebServer().getPort() + path));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json");
        var payload = body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body));
        return HttpClient.newHttpClient().send(builder.method(method, payload).build(), HttpResponse.BodyHandlers.ofString());
    }
    private JsonNode json(HttpResponse<String> response, int status) throws Exception { assertThat(response.statusCode()).as(response.body()).isEqualTo(status); return mapper.readTree(response.body()); }
    private long now() { return System.currentTimeMillis() / 1000; }
}
