package com.medicare.patients;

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
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class PatientAccountHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    final ObjectMapper mapper = new ObjectMapper();
    final String route = "/api/v1/admin/patients", password = "Synthetic-password-123";
    String admin, patient, doctor;
    long linked, unlinked;

    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("patients.sqlite"),
                        "--logging.level.root=ERROR", "--spring.main.banner-mode=off");
        jdbc = app.getBean(JdbcTemplate.class);
        var accounts = app.getBean(AccountRepository.class);
        var tx = app.getBean(Transactions.class);
        String hash = app.getBean(PasswordHasher.class).hash(password);
        for (String role : List.of("admin", "patient", "doctor"))
            tx.required(() -> accounts.create(role + "@example.com", role, hash, role, System.currentTimeMillis() / 1000));
        tx.required(() -> accounts.create("other@example.com", "Other Patient", hash, "patient", System.currentTimeMillis() / 1000));
        linked = jdbc.queryForObject("select id from users where email='patient@example.com'", Long.class);
        unlinked = jdbc.queryForObject("select id from users where email='other@example.com'", Long.class);
        jdbc.update("insert into patients(id,code,user_id,full_name,birth_date,address,emergency_contact) values(101,'P-101',?,'Private name','1990-01-01','Secret address','Secret contact')", linked);
        jdbc.update("insert into patients(id,code,full_name) values(102,'LEGACY','Unlinked legacy')");
        admin = login("admin@example.com"); patient = login("patient@example.com"); doctor = login("doctor@example.com");
    }
    @AfterEach void stop() { if (app != null) app.close(); }
    HttpResponse<String> request(String method, String path, Object body, String token) throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.getWebServer().getPort() + path));
            if (token != null) builder.header("Authorization", "Bearer " + token);
            if (body != null) builder.header("Content-Type", "application/json");
            String content = body instanceof String ? (String) body : mapper.writeValueAsString(body);
            return client.send(builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(content)).build(), HttpResponse.BodyHandlers.ofString());
        }
    }
    JsonNode json(HttpResponse<String> response, int code) throws Exception { assertThat(response.statusCode()).as(response.body()).isEqualTo(code); return mapper.readTree(response.body()); }
    String login(String email) throws Exception { return json(request("POST", "/api/v1/auth/login", Map.of("email", email, "password", password), null), 200).get("token").asText(); }
    long count(String sql) { return jdbc.queryForObject(sql, Long.class); }

    @Test void listDetailFiltersAndSafeProjection() throws Exception {
        JsonNode list = json(request("GET", route, null, admin), 200);
        assertThat(list.get("total").asLong()).isEqualTo(2);
        assertThat(list.get("items").size()).isEqualTo(2);
        assertThat(list.toString()).doesNotContain("birthDate", "address", "emergency", "Private name", "password", "token", "hash", "roles");
        assertThat(json(request("GET", route + "?q=p-101&status=active", null, admin), 200).get("total").asLong()).isEqualTo(1);
        assertThat(json(request("GET", route + "?size=1&page=1", null, admin), 200).get("items").size()).isEqualTo(1);
        assertThat(json(request("GET", route + "?page=99", null, admin), 200).get("items").isEmpty()).isTrue();
        assertThat(json(request("GET", route + "/" + linked, null, admin), 200).get("patientId").asLong()).isEqualTo(101);
        assertThat(json(request("GET", route + "/" + unlinked, null, admin), 200).get("patientId").isNull()).isTrue();
        assertThat(request("GET", route + "/102", null, admin).statusCode()).isEqualTo(404);
        for (String query : List.of("?size=101", "?page=-1", "?status=locked", "?page=abc")) assertThat(request("GET", route + query, null, admin).statusCode()).isEqualTo(400);
    }

    @Test void onlyExclusivePatientRoleCanBeViewedOrChanged() throws Exception {
        long doctorId = jdbc.queryForObject("select id from users where email='doctor@example.com'", Long.class);
        long adminId = jdbc.queryForObject("select id from users where email='admin@example.com'", Long.class);
        int adminRole = jdbc.queryForObject("select id from roles where code='admin'", Integer.class);
        jdbc.update("insert into user_roles(user_id,role_id) values(?,?)", unlinked, adminRole);
        assertThat(json(request("GET", route, null, admin), 200).get("total").asLong()).isEqualTo(1);
        for (long id : List.of(doctorId, adminId, unlinked, 999L)) {
            assertThat(request("GET", route + "/" + id, null, admin).statusCode()).isEqualTo(404);
            assertThat(request("PATCH", route + "/" + id + "/status", Map.of("status", "disabled"), admin).statusCode()).isEqualTo(404);
        }
        assertThat(count("select count(*) from audit_logs where entity_type='patient_account'")).isZero();
        assertThat(jdbc.queryForObject("select status from users where id=?", String.class, unlinked)).isEqualTo("active");
    }

    @Test void disableRevokesTokensAndBlocksNewBookingButPreservesHistory() throws Exception {
        jdbc.update("insert into clinics(id,code,name) values(1,'C1','Clinic')");
        jdbc.update("insert into doctors(id,user_id,license_number) values(1,(select id from users where email='doctor@example.com'),'D1')");
        jdbc.update("insert into doctor_clinics(id,doctor_id,clinic_id) values(1,1,1)");
        jdbc.update("insert into doctor_shifts(id,assignment_id,starts_at,ends_at) values(1,1,1800000000,1800020000)");
        jdbc.update("insert into appointments(id,code,patient_id,shift_id,starts_at,ends_at,status) values(1,'OLD',101,1,1800000000,1800001800,'completed')");
        jdbc.update("insert into encounters(appointment_id,patient_id,chief_complaint) values(1,101,'Historical care')");
        JsonNode disabled = json(request("PATCH", route + "/" + linked + "/status", Map.of("status", "disabled"), admin), 200);
        assertThat(disabled.get("status").asText()).isEqualTo("disabled");
        assertThat(request("GET", "/api/v1/auth/me", null, patient).statusCode()).isEqualTo(401);
        assertThat(request("POST", "/api/v1/auth/login", Map.of("email", "patient@example.com", "password", password), null).statusCode()).isEqualTo(401);
        assertThat(count("select count(*) from refresh_sessions where user_id=" + linked + " and revoked_at is null")).isZero();
        assertThatThrownBy(() -> jdbc.update("insert into appointments(code,patient_id,shift_id,starts_at,ends_at) values('NEW',101,1,1800003600,1800005400)")).isInstanceOf(RuntimeException.class);
        assertThat(count("select count(*) from appointments")).isEqualTo(1);
        assertThat(count("select count(*) from encounters")).isEqualTo(1);
        jdbc.update("update appointments set reason='Historical processing' where id=1");
        json(request("PATCH", route + "/" + linked + "/status", Map.of("status", "active"), admin), 200);
        assertThat(request("GET", "/api/v1/auth/me", null, patient).statusCode()).isEqualTo(401);
        assertThat(login("patient@example.com")).isNotBlank();
        assertThat(jdbc.update("insert into appointments(code,patient_id,shift_id,starts_at,ends_at) values('NEW2',101,1,1800003600,1800005400)")).isEqualTo(1);
        json(request("PATCH", route + "/" + linked + "/status", Map.of("status", "active"), admin), 200);
        assertThat(count("select count(*) from audit_logs where entity_type='patient_account'")).isEqualTo(3);
    }

    @Test void auditFailureRollsBackStatusAndSessionRevocation() throws Exception {
        jdbc.execute("create trigger reject_patient_audit before insert on audit_logs when new.entity_type='patient_account' begin select raise(ABORT,'synthetic audit failure');end");
        var response = request("PATCH", route + "/" + linked + "/status", Map.of("status", "disabled"), admin);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(500);
        assertThat(response.body()).doesNotContain("synthetic", "SQL", "hash");
        assertThat(jdbc.queryForObject("select status from users where id=?", String.class, linked)).isEqualTo("active");
        assertThat(request("GET", "/api/v1/auth/me", null, patient).statusCode()).isEqualTo(200);
    }

    @Test void rolesAndInvalidInputCannotMutate() throws Exception {
        for (String token : Arrays.asList(null, patient, doctor)) for (String path : List.of(route, route + "/" + linked, route + "/" + linked + "/status")) {
            boolean patch = path.endsWith("status");
            assertThat(request(patch ? "PATCH" : "GET", path, patch ? Map.of("status", "disabled") : null, token).statusCode()).isEqualTo(token == null ? 401 : 403);
        }
        for (String body : List.of("{}", "{\"status\":null}", "{\"status\":\"locked\"}", "{\"status\":1}", "{\"status\":\"disabled\",\"roles\":[\"admin\"]}"))
            assertThat(request("PATCH", route + "/" + linked + "/status", body, admin).statusCode()).as(body).isEqualTo(400);
        assertThat(request("PATCH", route + "/0/status", Map.of("status", "disabled"), admin).statusCode()).isEqualTo(400);
        assertThat(count("select count(*) from audit_logs where entity_type='patient_account'")).isZero();
    }
}
