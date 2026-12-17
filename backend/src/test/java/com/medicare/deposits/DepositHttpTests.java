package com.medicare.deposits;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicare.bootstrap.MedicareApplication;
import com.medicare.identity.application.port.out.AccountRepository;
import com.medicare.identity.application.port.out.PasswordHasher;
import com.medicare.identity.application.port.out.Transactions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class DepositHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    ObjectMapper mapper = new ObjectMapper();
    String patientToken, otherToken, adminToken;
    long appointmentId;

    @BeforeEach
    void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0",
                        "--medicare.database-path=" + temp.resolve("deposits.sqlite"),
                        "--logging.level.root=ERROR",
                        "--spring.main.banner-mode=off");
        jdbc = app.getBean(JdbcTemplate.class);
        var accounts = app.getBean(AccountRepository.class);
        var tx = app.getBean(Transactions.class);
        var hash = app.getBean(PasswordHasher.class).hash("Synthetic-password-123");
        tx.required(() -> accounts.create("admin@example.com", "Admin", hash, "admin", now()));
        tx.required(() -> accounts.create("doctor@example.com", "Doctor", hash, "doctor", now()));
        tx.required(() -> accounts.create("patient@example.com", "Patient One", hash, "patient", now()));
        tx.required(() -> accounts.create("other@example.com", "Patient Two", hash, "patient", now()));

        adminToken = login("admin@example.com");
        patientToken = login("patient@example.com");
        otherToken = login("other@example.com");

        long docUser = user("doctor@example.com");
        long p1User = user("patient@example.com");
        long p2User = user("other@example.com");

        jdbc.update("INSERT INTO clinics(id,code,name,timezone,is_active) VALUES(1,'CL-1','Clinic One','Asia/Ho_Chi_Minh',1)");
        jdbc.update("INSERT INTO doctors(id,user_id,license_number,is_active) VALUES(1,?,'LIC-1',1)", docUser);
        jdbc.update("INSERT INTO doctor_clinics(id,doctor_id,clinic_id,is_active) VALUES(1,1,1,1)");
        long start = now() + 172_800;
        jdbc.update("INSERT INTO doctor_shifts(id,assignment_id,starts_at,ends_at,status) VALUES(1,1,?,?,'scheduled')", start, start + 1800);
        jdbc.update("INSERT INTO patients(id,user_id,code,full_name) VALUES(1,?,'P1','Patient One'),(2,?,'P2','Patient Two')", p1User, p2User);
        jdbc.update("INSERT INTO appointments(id,code,patient_id,shift_id,starts_at,ends_at,status,version) VALUES(10,'APT-10',1,1,?,?,'booked',0)", start, start + 1800);
        appointmentId = 10L;
    }

    @AfterEach
    void stop() {
        if (app != null) app.close();
    }

    @Test
    void fullDepositVietQrLifecycleAndRoleIsolation() throws Exception {
        // Admin updates default deposit settings
        JsonNode updatedSettings = json(request("PUT", "/api/v1/admin/deposit-settings", adminToken, Map.of(
                "defaultAmountMinor", 120_000,
                "expiryMinutes", 20,
                "bankBin", "970436",
                "bankName", "Vietcombank",
                "accountNumber", "1029384756",
                "accountHolder", "PHONG KHAM MEDICARE"
        )), 200);
        assertThat(updatedSettings.get("defaultAmountMinor").asLong()).isEqualTo(120_000L);

        // Patient cannot access admin settings mutation
        assertThat(request("PUT", "/api/v1/admin/deposit-settings", patientToken, Map.of(
                "defaultAmountMinor", 100_000, "expiryMinutes", 15, "bankBin", "970436",
                "bankName", "VCB", "accountNumber", "123456", "accountHolder", "TEST"
        )).statusCode()).isEqualTo(403);

        // Patient creates deposit with default amount (120,000 VND)
        JsonNode created = json(request("POST", "/api/v1/me/appointments/" + appointmentId + "/deposit", patientToken, Map.of()), 201);
        long depositId = created.get("id").asLong();
        assertThat(created.get("amountMinor").asLong()).isEqualTo(120_000L);
        assertThat(created.get("status").asText()).isEqualTo("pending");
        assertThat(created.get("qrPayload").asText()).startsWith("000201010212").contains("5303704");

        // Cross-patient isolation
        assertThat(request("GET", "/api/v1/me/deposits/" + depositId, otherToken).statusCode()).isEqualTo(404);
        assertThat(request("POST", "/api/v1/me/appointments/" + appointmentId + "/deposit", otherToken, Map.of()).statusCode()).isEqualTo(404);

        // Sandbox confirm transitions to paid
        JsonNode paid = json(request("POST", "/api/v1/me/deposits/" + depositId + "/confirm-sandbox", patientToken, Map.of("version", 0)), 200);
        assertThat(paid.get("status").asText()).isEqualTo("paid");
        assertThat(paid.get("version").asLong()).isEqualTo(1L);

        // Stale version rejected
        assertThat(request("POST", "/api/v1/admin/deposits/" + depositId + "/refund", adminToken, Map.of("version", 0, "reason", "Late version")).statusCode())
                .isEqualTo(409);

        // Admin refunds paid deposit
        JsonNode refunded = json(request("POST", "/api/v1/admin/deposits/" + depositId + "/refund", adminToken, Map.of("version", 1, "reason", "Patient cancelled appointment")).statusCode() == 200
                ? request("GET", "/api/v1/me/deposits/" + depositId, patientToken) : null, 200);
        assertThat(refunded.get("status").asText()).isEqualTo("refunded");
        assertThat(refunded.get("refundReason").asText()).isEqualTo("Patient cancelled appointment");

        // Append-only deposit_events contains created -> paid_sandbox -> refunded
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM deposit_events WHERE deposit_id = ?", Integer.class, depositId)).isEqualTo(3);

        // Patient can create a new custom-amount deposit (200,000 VND) after previous one was refunded
        JsonNode second = json(request("POST", "/api/v1/me/appointments/" + appointmentId + "/deposit", patientToken, Map.of("amountMinor", 200_000)), 201);
        assertThat(second.get("amountMinor").asLong()).isEqualTo(200_000L);
        assertThat(second.get("qrPayload").asText()).contains("5406200000");

        // Admin confirms second deposit directly
        JsonNode adminConfirmed = json(request("POST", "/api/v1/admin/deposits/" + second.get("id").asLong() + "/confirm",
                adminToken, Map.of("version", 0, "providerReference", "VCB-FT-99999")), 200);
        assertThat(adminConfirmed.get("status").asText()).isEqualTo("paid");
        assertThat(adminConfirmed.get("providerReference").asText()).isEqualTo("VCB-FT-99999");
    }

    private long user(String email) {
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }

    private String login(String email) throws Exception {
        return json(request("POST", "/api/v1/auth/login", null, Map.of("email", email, "password", "Synthetic-password-123")), 200)
                .get("token").asText();
    }

    private HttpResponse<String> request(String method, String path, String token, Object body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + app.getWebServer().getPort() + path));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json");
        var payload = body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body));
        return HttpClient.newHttpClient().send(builder.method(method, payload).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> request(String method, String path, String token) throws Exception {
        return request(method, path, token, null);
    }

    private JsonNode json(HttpResponse<String> response, int status) throws Exception {
        assertThat(response).isNotNull();
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        return mapper.readTree(response.body());
    }

    private long now() {
        return System.currentTimeMillis() / 1000;
    }
}
