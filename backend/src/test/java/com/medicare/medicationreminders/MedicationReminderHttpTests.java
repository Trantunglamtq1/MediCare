package com.medicare.medicationreminders;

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
import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class MedicationReminderHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    ObjectMapper mapper = new ObjectMapper();
    String patientToken, otherToken;

    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("medication-reminders.sqlite"),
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
        jdbc.update("insert into medications(id,code,name,stock_unit,is_active) values(10,'MED-10','Synthetic medicine','tablet',1)");
    }

    @AfterEach void stop() { if (app != null) app.close(); }

    @Test void createsOwnPlanRecordsIdempotentIntakeAndPreservesHistoryWhenStopped() throws Exception {
        LocalDate scheduledDate = LocalDate.now(ZoneOffset.UTC).minusDays(1);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("medicationId", 10);
        body.put("doseText", "1 tablet");
        body.put("startsOn", scheduledDate.minusDays(1).toString());
        body.put("endsOn", scheduledDate.plusDays(2).toString());
        body.put("timezone", "UTC");
        body.put("times", List.of(Map.of("localTime", "08:00", "weekdaysMask", 127)));
        JsonNode created = json(request("POST", "/api/v1/me/medication-reminders", patientToken, body), 200);
        long planId = created.get("id").asLong();
        assertThat(json(request("GET", "/api/v1/me/medication-reminders", patientToken), 200).get("total").asLong()).isEqualTo(1);
        assertThat(request("GET", "/api/v1/me/medication-reminders/" + planId + "/intakes", otherToken).statusCode()).isEqualTo(404);

        long scheduledAt = scheduledDate.atTime(8, 0).toEpochSecond(ZoneOffset.UTC);
        Map<String, Object> intake = Map.of("scheduledAt", scheduledAt, "status", "taken");
        JsonNode first = json(request("POST", "/api/v1/me/medication-reminders/" + planId + "/intakes", patientToken, intake), 200);
        JsonNode replay = json(request("POST", "/api/v1/me/medication-reminders/" + planId + "/intakes", patientToken, intake), 200);
        assertThat(replay.get("id").asLong()).isEqualTo(first.get("id").asLong());
        assertThat(request("POST", "/api/v1/me/medication-reminders/" + planId + "/intakes", patientToken,
                Map.of("scheduledAt", scheduledAt, "status", "skipped")).statusCode()).isEqualTo(409);

        assertThat(json(request("DELETE", "/api/v1/me/medication-reminders/" + planId, patientToken), 200)
                .get("status").asText()).isEqualTo("completed");
        assertThat(json(request("GET", "/api/v1/me/medication-reminders/" + planId + "/intakes", patientToken), 200)
                .get("total").asLong()).isEqualTo(1);
    }

    @Test void linkedPlanUsesThePatientsActivePrescriptionDose() throws Exception {
        long base = now() + 172800;
        var hash = app.getBean(PasswordHasher.class).hash("Synthetic-password-123");
        jdbc.update("insert into clinics(id,code,name) values(1,'C1','Clinic')");
        jdbc.update("insert into users(id,email,full_name,password_hash,status,created_at) values(99,'doctor@example.com','Doctor',?,'active',?)", hash, now());
        jdbc.update("insert into doctors(id,user_id,license_number) values(1,99,'LIC-1')");
        jdbc.update("insert into doctor_clinics(id,doctor_id,clinic_id) values(1,1,1)");
        jdbc.update("insert into doctor_shifts(id,assignment_id,starts_at,ends_at) values(1,1,?,?)", base, base + 3600);
        jdbc.update("insert into appointments(id,code,patient_id,shift_id,starts_at,ends_at,status) values(1,'A1',1,1,?,?, 'completed')", base, base + 1800);
        jdbc.update("insert into encounters(id,appointment_id,patient_id) values(1,1,1)");
        jdbc.update("insert into prescriptions(id,code,encounter_id,patient_id,status,version) values(1,'RX-1',1,1,'active',0)");
        jdbc.update("insert into prescription_items(id,prescription_id,patient_id,medication_id,dose_text,quantity) values(1,1,1,10,'2 tablets',2)");

        LocalDate start = LocalDate.now(ZoneOffset.UTC);
        JsonNode created = json(request("POST", "/api/v1/me/medication-reminders", patientToken, Map.of(
                "medicationId", 10, "prescriptionItemId", 1, "startsOn", start.toString(),
                "timezone", "UTC", "times", List.of(Map.of("localTime", "08:00", "weekdaysMask", 127)))), 200);
        assertThat(created.get("doseText").asText()).isEqualTo("2 tablets");
    }

    @Test void resolvesPatientProfileIdWhenUserIdDiffersFromPatientId() throws Exception {
        var accounts = app.getBean(AccountRepository.class);
        var tx = app.getBean(Transactions.class);
        var hash = app.getBean(PasswordHasher.class).hash("Synthetic-password-123");
        // Create an admin first so the new patient user gets a higher users.id than its patients.id
        tx.required(() -> accounts.create("admin-offset@example.com", "Admin Offset", hash, "admin", now()));
        tx.required(() -> accounts.create("offset-patient@example.com", "Offset Patient", hash, "patient", now()));
        long offsetUserId = user("offset-patient@example.com");
        long offsetPatientId = 50L;
        assertThat(offsetUserId).isNotEqualTo(offsetPatientId);
        jdbc.update("insert into patients(id,user_id,code,full_name) values(?,?,'P-OFF','Offset Patient')", offsetPatientId, offsetUserId);

        long base = now() + 172800;
        jdbc.update("insert into clinics(id,code,name) values(2,'C2','Clinic 2')");
        jdbc.update("insert into users(id,email,full_name,password_hash,status,created_at) values(199,'doctor2@example.com','Doctor 2',?,'active',?)", hash, now());
        jdbc.update("insert into doctors(id,user_id,license_number) values(2,199,'LIC-2')");
        jdbc.update("insert into doctor_clinics(id,doctor_id,clinic_id) values(2,2,2)");
        jdbc.update("insert into doctor_shifts(id,assignment_id,starts_at,ends_at) values(2,2,?,?)", base, base + 3600);
        jdbc.update("insert into appointments(id,code,patient_id,shift_id,starts_at,ends_at,status) values(2,'A2',?,2,?,?, 'completed')", offsetPatientId, base, base + 1800);
        jdbc.update("insert into encounters(id,appointment_id,patient_id) values(2,2,?)", offsetPatientId);
        jdbc.update("insert into prescriptions(id,code,encounter_id,patient_id,status,version) values(2,'RX-2',2,?,'active',0)", offsetPatientId);
        jdbc.update("insert into prescription_items(id,prescription_id,patient_id,medication_id,dose_text,quantity) values(2,2,?,10,'1 capsule',10)", offsetPatientId);

        String offsetToken = login("offset-patient@example.com");
        LocalDate start = LocalDate.now(ZoneOffset.UTC).minusDays(1);
        JsonNode created = json(request("POST", "/api/v1/me/medication-reminders", offsetToken, Map.of(
                "medicationId", 10, "prescriptionItemId", 2, "startsOn", start.toString(),
                "timezone", "UTC", "times", List.of(Map.of("localTime", "08:00", "weekdaysMask", 127)))), 200);
        assertThat(created.get("doseText").asText()).isEqualTo("1 capsule");
        long planId = created.get("id").asLong();
        assertThat(json(request("GET", "/api/v1/me/medication-reminders", offsetToken), 200).get("total").asLong()).isEqualTo(1);
        long scheduledAt = start.atTime(8, 0).toEpochSecond(ZoneOffset.UTC);
        json(request("POST", "/api/v1/me/medication-reminders/" + planId + "/intakes", offsetToken,
                Map.of("scheduledAt", scheduledAt, "status", "taken")), 200);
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
