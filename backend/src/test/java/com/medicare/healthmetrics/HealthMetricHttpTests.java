package com.medicare.healthmetrics;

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

class HealthMetricHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    ObjectMapper mapper = new ObjectMapper();
    String patientToken, otherToken;

    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("health-metrics.sqlite"),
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
    }

    @AfterEach void stop() { if (app != null) app.close(); }

    @Test void ownsFiltersCorrectsWithVersionAndSoftHidesWithAudit() throws Exception {
        long measuredAt = now() - 60;
        JsonNode created = json(request("POST", "/api/v1/me/health-metrics", patientToken,
                Map.of("metricType", "weight", "valuePrimary", 70.5, "unit", "kg", "measuredAt", measuredAt)), 200);
        long id = created.get("id").asLong();
        assertThat(created.get("version").asLong()).isZero();
        assertThat(json(request("GET", "/api/v1/me/health-metrics?metricType=weight&page=0&size=20", patientToken), 200)
                .get("total").asLong()).isEqualTo(1);
        assertThat(request("GET", "/api/v1/me/health-metrics/" + id, otherToken).statusCode()).isEqualTo(404);

        JsonNode updated = json(request("PATCH", "/api/v1/me/health-metrics/" + id, patientToken,
                Map.of("metricType", "weight", "valuePrimary", 71.2, "unit", "kg", "measuredAt", measuredAt, "version", 0)), 200);
        assertThat(updated.get("version").asLong()).isEqualTo(1);
        assertThat(request("PATCH", "/api/v1/me/health-metrics/" + id, patientToken,
                Map.of("metricType", "weight", "valuePrimary", 72, "unit", "kg", "measuredAt", measuredAt, "version", 0)).statusCode()).isEqualTo(409);
        assertThat(json(request("DELETE", "/api/v1/me/health-metrics/" + id, patientToken), 200).get("visible").asBoolean()).isFalse();
        assertThat(json(request("GET", "/api/v1/me/health-metrics", patientToken), 200).get("total").asLong()).isZero();
        assertThat(jdbc.queryForObject("select count(*) from health_metric_revisions where metric_id=?", Integer.class, id)).isEqualTo(3);
    }

    private long user(String email) { return jdbc.queryForObject("select id from users where email=?", Long.class, email); }
    private String login(String email) throws Exception { return json(request("POST", "/api/v1/auth/login", null, Map.of("email", email, "password", "Synthetic-password-123")), 200).get("token").asText(); }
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
    private JsonNode json(HttpResponse<String> response, int status) throws Exception { assertThat(response.statusCode()).as(response.body()).isEqualTo(status); return mapper.readTree(response.body()); }
    private long now() { return System.currentTimeMillis() / 1000; }
}
