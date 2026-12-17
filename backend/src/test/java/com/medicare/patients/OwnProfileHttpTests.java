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

class OwnProfileHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    final ObjectMapper mapper = new ObjectMapper();
    final String route = "/api/v1/me/profile", password = "Synthetic-password-123";
    String patient, other, admin, doctor;
    long patientId, otherId;
    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("profile.sqlite"),
                        "--logging.level.root=ERROR", "--spring.main.banner-mode=off");
        jdbc = app.getBean(JdbcTemplate.class);
        register("patient@example.com", "Patient One"); register("other@example.com", "Patient Two");
        var accounts = app.getBean(AccountRepository.class); var tx = app.getBean(Transactions.class);
        String hash = app.getBean(PasswordHasher.class).hash(password);
        for (String role : List.of("admin", "doctor"))
            tx.required(() -> accounts.create(role + "@example.com", role, hash, role, System.currentTimeMillis() / 1000));
        patientId = jdbc.queryForObject("select id from users where email='patient@example.com'", Long.class);
        otherId = jdbc.queryForObject("select id from users where email='other@example.com'", Long.class);
        patient = login("patient@example.com"); other = login("other@example.com");
        admin = login("admin@example.com"); doctor = login("doctor@example.com");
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
    void register(String email, String name) throws Exception { json(request("POST", "/api/v1/auth/register", Map.of("email", email, "fullName", name, "password", password), null), 201); }
    String login(String email) throws Exception { return json(request("POST", "/api/v1/auth/login", Map.of("email", email, "password", password), null), 200).get("token").asText(); }
    long count(String sql) { return jdbc.queryForObject(sql, Long.class); }

    @Test void readsAndPatchesOnlyOwnProfileWithSafeFields() throws Exception {
        JsonNode before = json(request("GET", route, null, patient), 200);
        assertThat(before.get("accountId").asLong()).isEqualTo(patientId);
        long profileId = before.get("patientId").asLong();
        assertThat(before.get("fullName").asText()).isEqualTo("Patient One");
        assertThat(before.toString()).doesNotContain("password", "token", "roles", "emergencyContact", "medical");
        JsonNode after = json(request("PATCH", route, Map.of("fullName", " Changed Name ", "birthDate", "2000-02-29",
                "sex", "female", "phone", " 0123 ", "address", " Home "), patient), 200);
        assertThat(after.get("fullName").asText()).isEqualTo("Changed Name");
        assertThat(after.get("birthDate").asText()).isEqualTo("2000-02-29");
        assertThat(after.get("phone").asText()).isEqualTo("0123");
        assertThat(after.get("address").asText()).isEqualTo("Home");
        assertThat(after.get("patientId").asLong()).isEqualTo(profileId);
        assertThat(json(request("GET", "/api/v1/auth/me", null, patient), 200).get("fullName").asText()).isEqualTo("Changed Name");
        assertThat(jdbc.queryForObject("select full_name from users where id=?", String.class, patientId)).isEqualTo("Changed Name");
        assertThat(jdbc.queryForObject("select phone from users where id=?", String.class, patientId)).isEqualTo("0123");
        assertThat(json(request("GET", route, null, other), 200).get("accountId").asLong()).isEqualTo(otherId);
        assertThat(count("select count(*) from audit_logs where entity_type='patient_profile'")).isEqualTo(1);
    }
    @Test void partialClearAndStrictInput() throws Exception {
        json(request("PATCH", route, Map.of("phone", "0123", "address", "Home"), patient), 200);
        JsonNode cleared = json(request("PATCH", route, "{\"phone\":null,\"address\":\" \"}", patient), 200);
        assertThat(cleared.get("phone").isNull()).isTrue(); assertThat(cleared.get("address").isNull()).isTrue();
        for (String body : List.of("{}", "{\"fullName\":null}", "{\"fullName\":\" \"}",
                "{\"sex\":null}", "{\"sex\":\"invalid\"}", "{\"birthDate\":\"2026-02-30\"}",
                "{\"birthDate\":\"2999-01-01\"}", "{\"phone\":3}", "{\"email\":\"evil@example.com\"}",
                "{\"patientId\":123}", "{\"roles\":[\"admin\"]}", "{\"phone\":\"1\",\"phone\":\"2\"}"))
            assertThat(request("PATCH", route, body, patient).statusCode()).as(body).isEqualTo(400);
        assertThat(count("select count(*) from audit_logs where entity_type='patient_profile'")).isEqualTo(2);
    }
    @Test void rolesAndMissingOwnProfileCannotReadOrWrite() throws Exception {
        for (String token : Arrays.asList(null, admin, doctor)) for (String method : List.of("GET", "PATCH"))
            assertThat(request(method, route, method.equals("PATCH") ? Map.of("fullName", "Evil") : null, token).statusCode()).isEqualTo(token == null ? 401 : 403);
        assertThat(request("GET", route + "/" + otherId, null, patient).statusCode()).isEqualTo(404);
        jdbc.update("delete from patients where user_id=?", patientId);
        assertThat(request("GET", route, null, patient).statusCode()).isEqualTo(404);
        assertThat(request("PATCH", route, Map.of("fullName", "No profile"), patient).statusCode()).isEqualTo(404);
        assertThat(json(request("GET", route, null, other), 200).get("fullName").asText()).isEqualTo("Patient Two");
        assertThat(count("select count(*) from audit_logs where entity_type='patient_profile'")).isZero();
    }
    @Test void auditFailureRollsBackBothAccountAndProfile() throws Exception {
        jdbc.execute("create trigger reject_own_profile_audit before insert on audit_logs when new.entity_type='patient_profile' begin select raise(ABORT,'synthetic audit failure');end");
        var response = request("PATCH", route, Map.of("fullName", "Failed", "phone", "999"), patient);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(500);
        assertThat(response.body()).doesNotContain("synthetic", "SQL", "hash");
        assertThat(json(request("GET", route, null, patient), 200).get("fullName").asText()).isEqualTo("Patient One");
        assertThat(jdbc.queryForObject("select full_name from users where id=?", String.class, patientId)).isEqualTo("Patient One");
        assertThat(jdbc.queryForObject("select phone from users where id=?", String.class, patientId)).isNull();
    }
}
