package com.medicare.followup;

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

class FollowUpHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    ObjectMapper mapper = new ObjectMapper();
    String doctorToken, patientToken, otherPatientToken;

    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("follow-up.sqlite"),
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
        jdbc.update("insert into clinics(id,code,name) values(1,'C1','Clinic')");
        jdbc.update("insert into doctors(id,user_id,license_number) values(1,?,'LIC-1')", doctorUser);
        jdbc.update("insert into doctor_clinics(id,doctor_id,clinic_id) values(1,1,1)");
        long base = now() + 172800;
        jdbc.update("insert into doctor_shifts(id,assignment_id,starts_at,ends_at) values(1,1,?,?)", base, base + 7200);
        jdbc.update("insert into appointments(id,code,patient_id,shift_id,starts_at,ends_at,status) values(1,'A1',1,1,?,?, 'completed')", base, base + 1800);
        jdbc.update("insert into encounters(id,appointment_id,patient_id,status,version) values(1,1,1,'completed',0)");
    }

    @AfterEach void stop() { if (app != null) app.close(); }

    @Test void doctorCreatesAndPatientReadsWithoutBookingSideEffect() throws Exception {
        long start = now() + 86400;
        JsonNode created = json(request("POST", "/api/v1/doctor/medical-records/1/follow-ups", doctorToken,
                Map.of("startsAt", start, "endsAt", start + 86400, "notes", "review")), 201);
        assertThat(created.get("encounterId").asLong()).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from appointments", Long.class)).isEqualTo(1);
        assertThat(json(request("GET", "/api/v1/me/follow-ups", patientToken), 200).size()).isEqualTo(1);
        assertThat(json(request("GET", "/api/v1/me/follow-ups", otherPatientToken), 200).size()).isZero();
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where action='follow_up.created'", Long.class)).isEqualTo(1);
    }

    @Test void wrongDoctorAndInvalidWindowAreRejected() throws Exception {
        long start = now() + 86400;
        assertThat(request("POST", "/api/v1/doctor/medical-records/999/follow-ups", doctorToken,
                Map.of("startsAt", start, "endsAt", start + 1, "notes", "review")).statusCode()).isEqualTo(404);
        assertThat(request("POST", "/api/v1/doctor/medical-records/1/follow-ups", doctorToken,
                Map.of("startsAt", start + 10, "endsAt", start, "notes", "review")).statusCode()).isEqualTo(400);
    }

    private JsonNode json(HttpResponse<String> response, int status) throws Exception {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        return mapper.readTree(response.body());
    }

    private HttpResponse<String> request(String method, String path, String token) throws Exception { return request(method, path, token, null); }
    private HttpResponse<String> request(String method, String path, String token, Object body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + app.getWebServer().getPort() + path))
                .header("Authorization", "Bearer " + token).header("Content-Type", "application/json");
        if ("POST".equals(method)) builder.POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
        else builder.GET();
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
