package com.medicare.patientresults;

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

class PatientMedicalResultsHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    ObjectMapper mapper = new ObjectMapper();
    String patientToken, otherPatientToken, doctorToken;

    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("results.sqlite"),
                        "--logging.level.root=ERROR", "--spring.main.banner-mode=off");
        jdbc = app.getBean(JdbcTemplate.class);
        var accounts = app.getBean(AccountRepository.class);
        var tx = app.getBean(Transactions.class);
        var hasher = app.getBean(PasswordHasher.class);
        String hash = hasher.hash("Synthetic-password-123");
        tx.required(() -> accounts.create("doctor@example.com", "Doctor", hash, "doctor", now()));
        tx.required(() -> accounts.create("patient@example.com", "Patient", hash, "patient", now()));
        tx.required(() -> accounts.create("other@example.com", "Other", hash, "patient", now()));
        doctorToken = login("doctor@example.com");
        patientToken = login("patient@example.com");
        otherPatientToken = login("other@example.com");
        long doctorUser = user("doctor@example.com");
        long patientUser = user("patient@example.com");
        long otherUser = user("other@example.com");
        jdbc.update("insert into patients(id,user_id,code,full_name) values(1,?,'P1','Patient One'),(2,?,'P2','Patient Two')", patientUser, otherUser);
        jdbc.update("insert into clinics(id,code,name) values(1,'C1','Clinic One')");
        jdbc.update("insert into doctors(id,user_id,license_number) values(1,?,'LIC-1')", doctorUser);
        jdbc.update("insert into doctor_clinics(id,doctor_id,clinic_id) values(1,1,1)");
        long now = now();
        encounter(1, 1, 1, now - 20_000, "completed");
        encounter(2, 2, 1, now - 50_000, "draft");
        encounter(3, 3, 2, now - 80_000, "completed");
        jdbc.update("insert into medications(id,code,name,stock_unit,is_active) values(1,'AMOX','Amoxicillin','tablet',1)");
        prescription(10, "RX-10", 1, 1, "active", now - 19_800, null);
        prescription(11, "RX-11", 1, 1, "cancelled", now - 19_700, "Changed treatment");
        prescription(12, "RX-12", 2, 1, "active", now - 49_800, null);
        prescription(13, "RX-13", 3, 2, "active", now - 79_800, null);
        jdbc.update("insert into prescription_items(id,prescription_id,patient_id,medication_id,dose_text,route,frequency_text,duration_days,quantity,instructions) values(71,10,1,1,'500 mg','oral','2/day',7,14,'Complete the course'),(72,11,1,1,'250 mg','oral','1/day',3,3,'Cancelled course')");
    }

    private void encounter(long id, long appointmentId, long patient, long created, String status) {
        long start = created - 7200;
        jdbc.update("insert into doctor_shifts(id,assignment_id,starts_at,ends_at) values(?,1,?,?)", id, start, start + 7200);
        jdbc.update("insert into appointments(id,code,patient_id,shift_id,starts_at,ends_at,status) values(?,?,?, ?,?,?,?)",
                appointmentId, "A" + appointmentId, patient, id, start, start + 1800, "completed");
        jdbc.update("insert into encounters(id,appointment_id,patient_id,status,version,diagnosis_notes,created_at) values(?,?,?,?,0,'Internal diagnosis note',?)",
                id, appointmentId, patient, status, created);
    }

    private void prescription(long id, String code, long encounter, long patient, String status, long created, String reason) {
        jdbc.update("insert into prescriptions(id,code,encounter_id,patient_id,status,notes,version,cancelled_reason,created_at) values(?,?,?,?,?,'Doctor instructions',0,?,?)",
                id, code, encounter, patient, status, reason, created);
    }

    @AfterEach void stop() { if (app != null) app.close(); }

    @Test void exposesOnlyOwnCompletedMedicalRecordsAndSafeFields() throws Exception {
        JsonNode page = json(request("GET", "/api/v1/me/medical-records?page=0&size=20", patientToken), 200);
        assertThat(page.get("total").asLong()).isEqualTo(1);
        JsonNode record = page.get("items").get(0);
        assertThat(record.get("status").asText()).isEqualTo("completed");
        assertThat(record.get("diagnosisNotes").asText()).isEqualTo("Internal diagnosis note");
        assertThat(record.has("version")).isFalse();
        assertThat(record.has("revisions")).isFalse();
        assertThat(json(request("GET", "/api/v1/me/medical-records/1", patientToken), 200).get("id").asLong()).isEqualTo(1);
        assertThat(request("GET", "/api/v1/me/medical-records/2", patientToken).statusCode()).isEqualTo(404);
        assertThat(request("GET", "/api/v1/me/medical-records/3", patientToken).statusCode()).isEqualTo(404);
    }

    @Test void exposesOwnPrescriptionHistoryWithItemsAndRejectsWrongActorOrPaging() throws Exception {
        JsonNode page = json(request("GET", "/api/v1/me/prescriptions?page=0&size=20", patientToken), 200);
        assertThat(page.get("total").asLong()).isEqualTo(2);
        assertThat(page.get("items").findValuesAsText("status")).contains("active", "cancelled");
        JsonNode detail = json(request("GET", "/api/v1/me/prescriptions/10", patientToken), 200);
        assertThat(detail.get("items").get(0).get("instructions").asText()).isEqualTo("Complete the course");
        assertThat(detail.has("version")).isFalse();
        assertThat(detail.has("cancelledReason")).isFalse();
        assertThat(request("GET", "/api/v1/me/prescriptions/12", patientToken).statusCode()).isEqualTo(404);
        assertThat(request("GET", "/api/v1/me/prescriptions/13", patientToken).statusCode()).isEqualTo(404);
        assertThat(request("GET", "/api/v1/me/prescriptions?page=0&size=101", patientToken).statusCode()).isEqualTo(400);
        assertThat(request("GET", "/api/v1/me/prescriptions", doctorToken).statusCode()).isEqualTo(403);
        assertThat(request("GET", "/api/v1/me/medical-records", otherPatientToken).statusCode()).isEqualTo(200);
    }

    private long user(String email) { return jdbc.queryForObject("select id from users where email=?", Long.class, email); }
    private JsonNode json(HttpResponse<String> response, int status) throws Exception { assertThat(response.statusCode()).as(response.body()).isEqualTo(status); return mapper.readTree(response.body()); }
    private HttpResponse<String> request(String method, String path, String token) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + app.getWebServer().getPort() + path)).header("Authorization", "Bearer " + token);
        return HttpClient.newHttpClient().send(builder.method(method, HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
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
