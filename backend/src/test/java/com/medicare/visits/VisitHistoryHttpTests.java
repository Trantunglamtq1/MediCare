package com.medicare.visits;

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

class VisitHistoryHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    ObjectMapper mapper = new ObjectMapper();
    String patientToken, otherPatientToken, doctorToken;

    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("visits.sqlite"),
                        "--logging.level.root=ERROR", "--spring.main.banner-mode=off");
        jdbc = app.getBean(JdbcTemplate.class);
        var accounts = app.getBean(AccountRepository.class);
        var tx = app.getBean(Transactions.class);
        var hasher = app.getBean(PasswordHasher.class);
        String hash = hasher.hash("Synthetic-password-123");
        tx.required(() -> accounts.create("doctor@example.com", "Doctor", hash, "doctor", now()));
        tx.required(() -> accounts.create("patient@example.com", "Patient", hash, "patient", now()));
        tx.required(() -> accounts.create("other@example.com", "Other", hash, "patient", now()));
        doctorToken = login("doctor@example.com"); patientToken = login("patient@example.com"); otherPatientToken = login("other@example.com");
        long doctorUser = jdbc.queryForObject("select id from users where email='doctor@example.com'", Long.class);
        long patientUser = jdbc.queryForObject("select id from users where email='patient@example.com'", Long.class);
        long otherUser = jdbc.queryForObject("select id from users where email='other@example.com'", Long.class);
        jdbc.update("insert into patients(id,user_id,code,full_name) values(1,?,'P1','Patient One'),(2,?,'P2','Patient Two')", patientUser, otherUser);
        jdbc.update("insert into clinics(id,code,name) values(1,'C1','Clinic One')");
        jdbc.update("insert into doctors(id,user_id,license_number) values(1,?,'LIC-1')", doctorUser);
        jdbc.update("insert into doctor_clinics(id,doctor_id,clinic_id) values(1,1,1)");
        long now = now();
        visit(1, 1, 1, now - 172800, "completed", 1);
        visit(2, 1, 2, now - 86400, "no_show", 2);
        visit(4, 2, 3, now - 259200, "completed", 4);
        long future = now + 172800;
        jdbc.update("insert into doctor_shifts(id,assignment_id,starts_at,ends_at) values(5,1,?,?)", future, future + 7200);
        jdbc.update("insert into appointments(id,code,patient_id,shift_id,starts_at,ends_at,status) values(3,'A3',1,5,?,?, 'booked')", future + 600, future + 2400);
    }

    private void visit(long id, long patient, long shift, long start, String status, long encounter) {
        jdbc.update("insert into doctor_shifts(id,assignment_id,starts_at,ends_at) values(?,1,?,?)", shift, start - 7200, start + 7200);
        jdbc.update("insert into appointments(id,code,patient_id,shift_id,starts_at,ends_at,status) values(?,?,?, ?,?,?,?)",
                id, "A" + id, patient, shift, start, start + 1800, status);
        jdbc.update("insert into encounters(id,appointment_id,patient_id,status,version,diagnosis_notes) values(?,?,?,?,0,'private note')",
                encounter, id, patient, "completed");
    }

    @AfterEach void stop() { if (app != null) app.close(); }

    @Test void listsOwnEndedVisitsWithFiltersAndExcludesFutureAndClinicalText() throws Exception {
        JsonNode page = json(request("GET", "/api/v1/me/visits?page=0&size=1", patientToken), 200);
        assertThat(page.get("total").asLong()).isEqualTo(2);
        assertThat(page.get("items").size()).isEqualTo(1);
        assertThat(page.get("items").get(0).has("chiefComplaint")).isFalse();
        assertThat(page.get("items").get(0).has("prescriptions")).isFalse();
        assertThat(json(request("GET", "/api/v1/me/visits?status=no_show", patientToken), 200).get("total").asLong()).isEqualTo(1);
        assertThat(json(request("GET", "/api/v1/me/visits?status=booked", patientToken), 400).get("code").asText()).isEqualTo("INVALID_INPUT");
    }

    @Test void detailIsOwnedAndWrongRoleOrPatientCannotRead() throws Exception {
        JsonNode detail = json(request("GET", "/api/v1/me/visits/1", patientToken), 200);
        assertThat(detail.get("doctorName").asText()).isEqualTo("Doctor");
        assertThat(request("GET", "/api/v1/me/visits/1", otherPatientToken).statusCode()).isEqualTo(404);
        assertThat(request("GET", "/api/v1/me/visits/1", doctorToken).statusCode()).isEqualTo(403);
    }

    private JsonNode json(HttpResponse<String> response, int status) throws Exception {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        return mapper.readTree(response.body());
    }

    private HttpResponse<String> request(String method, String path, String token) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + app.getWebServer().getPort() + path))
                .header("Authorization", "Bearer " + token);
        if ("GET".equals(method)) builder.GET();
        return HttpClient.newHttpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String login(String email) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + app.getWebServer().getPort() + "/api/v1/auth/login"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(
                        mapper.writeValueAsString(Map.of("email", email, "password", "Synthetic-password-123")))).build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return mapper.readTree(response.body()).get("token").asText();
    }

    private long now() { return System.currentTimeMillis() / 1000; }
}
