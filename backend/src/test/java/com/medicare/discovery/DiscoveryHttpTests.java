package com.medicare.discovery;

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

class DiscoveryHttpTests {
    @TempDir Path temp;
    ServletWebServerApplicationContext app;
    JdbcTemplate jdbc;
    final ObjectMapper mapper = new ObjectMapper();
    final String password = "Synthetic-password-123";
    String patient, admin, doctor;
    long alice, bob, carol;

    @BeforeEach void start() throws Exception {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + temp.resolve("discovery.sqlite"),
                        "--logging.level.root=ERROR", "--spring.main.banner-mode=off");
        jdbc = app.getBean(JdbcTemplate.class);
        var accounts = app.getBean(AccountRepository.class); var tx = app.getBean(Transactions.class);
        String hash = app.getBean(PasswordHasher.class).hash(password);
        tx.required(() -> accounts.create("admin@example.com", "Admin", hash, "admin", System.currentTimeMillis() / 1000));
        json(request("POST", "/api/v1/auth/register", Map.of("email", "patient@example.com",
                "fullName", "Synthetic Patient", "password", password), null), 201);
        admin = login("admin@example.com"); patient = login("patient@example.com");
        jdbc.update("insert into specialties(id,code,name) values(1,'CARD','Cardiology'),(2,'NEURO','Neurology')");
        jdbc.update("insert into clinics(id,code,name,address) values(1,'EAST','East Clinic','East Road'),(2,'WEST','West Clinic','West Road')");
        alice = create("alice@example.com", "Alice Doctor", "LIC-A", 1, 1);
        bob = create("bob@example.com", "Bob Doctor", "LIC-B", 2, 2);
        carol = create("carol@example.com", "Carol Doctor", "LIC-C", 2, 1);
        doctor = login("alice@example.com");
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
    long create(String email, String name, String license, int specialty, int clinic) throws Exception {
        return json(request("POST", "/api/v1/admin/doctors", Map.of("email", email, "fullName", name,
                "password", password, "licenseNumber", license, "specialtyIds", List.of(specialty),
                "clinicIds", List.of(clinic)), admin), 201).get("id").asLong();
    }
    JsonNode doctorList(String query) throws Exception { return json(request("GET", "/api/v1/doctors" + query, null, patient), 200); }

    @Test void catalogsAreBoundedFilteredAndClinicsActiveOnly() throws Exception {
        var specialties = json(request("GET", "/api/v1/specialties?q=card", null, patient), 200);
        assertThat(specialties.get("total").asLong()).isEqualTo(1);
        assertThat(specialties.get("items").get(0).get("code").asText()).isEqualTo("CARD");
        var clinics = json(request("GET", "/api/v1/clinics?size=1&page=1", null, patient), 200);
        assertThat(clinics.get("total").asLong()).isEqualTo(2);
        assertThat(clinics.get("items").get(0).get("code").asText()).isEqualTo("WEST");
        jdbc.update("update clinics set is_active=0 where id=2");
        assertThat(json(request("GET", "/api/v1/clinics", null, patient), 200).get("total").asLong()).isEqualTo(1);
        assertThat(json(request("GET", "/api/v1/clinics?q=west", null, patient), 200).get("total").asLong()).isZero();
        assertThat(json(request("GET", "/api/v1/specialties?page=99", null, patient), 200).get("items").isEmpty()).isTrue();
    }
    @Test void combinedFiltersStablePagingAndSafeDoctorView() throws Exception {
        var all = doctorList("");
        assertThat(all.get("total").asLong()).isEqualTo(3);
        assertThat(all.get("items").get(0).get("id").asLong()).isEqualTo(alice);
        assertThat(all.get("items").get(2).get("id").asLong()).isEqualTo(carol);
        assertThat(doctorList("?specialtyId=2&clinicId=1").get("items").get(0).get("id").asLong()).isEqualTo(carol);
        assertThat(doctorList("?specialtyId=1&clinicId=2").get("total").asLong()).isZero();
        assertThat(doctorList("?q=ALICE&specialtyId=1&clinicId=1").get("total").asLong()).isEqualTo(1);
        assertThat(doctorList("?size=1&page=1").get("items").get(0).get("id").asLong()).isEqualTo(bob);
        assertThat(doctorList("?page=99").get("items").isEmpty()).isTrue();
        assertThat(doctorList("?q=%27%20OR%201%3D1").get("total").asLong()).isZero();
        JsonNode detail = json(request("GET", "/api/v1/doctors/" + alice, null, patient), 200);
        assertThat(detail.get("licenseNumber").asText()).isEqualTo("LIC-A");
        assertThat(detail.get("specialtyIds").get(0).asLong()).isEqualTo(1);
        assertThat(detail.get("clinicIds").get(0).asLong()).isEqualTo(1);
        assertThat(detail.toString()).doesNotContain("email", "phone", "password", "token", "userId", "roles", "patient");
    }
    @Test void doctorAndAllRequiredAssignmentsMustRemainActive() throws Exception {
        jdbc.update("update doctors set is_active=0 where id=?", alice);
        assertThat(request("GET", "/api/v1/doctors/" + alice, null, patient).statusCode()).isEqualTo(404);
        jdbc.update("update users set status='disabled' where email='bob@example.com'");
        assertThat(request("GET", "/api/v1/doctors/" + bob, null, patient).statusCode()).isEqualTo(404);
        jdbc.update("update doctor_clinics set is_active=0 where doctor_id=?", carol);
        assertThat(request("GET", "/api/v1/doctors/" + carol, null, patient).statusCode()).isEqualTo(404);
        assertThat(doctorList("").get("total").asLong()).isZero();
        jdbc.update("update doctor_clinics set is_active=1 where doctor_id=?", carol);
        jdbc.update("update clinics set is_active=0 where id=1");
        assertThat(doctorList("").get("total").asLong()).isZero();
        jdbc.update("update clinics set is_active=1 where id=1");
        assertThat(doctorList("").get("total").asLong()).isEqualTo(1);
    }
    @Test void wrongRolesAndInvalidInputAreRejected() throws Exception {
        for (String token : Arrays.asList(null, admin, doctor))
            for (String path : List.of("/api/v1/specialties", "/api/v1/clinics", "/api/v1/doctors", "/api/v1/doctors/" + alice))
                assertThat(request("GET", path, null, token).statusCode()).isEqualTo(token == null ? 401 : 403);
        for (String query : List.of("?page=-1", "?size=101", "?page=abc", "?q=" + "x".repeat(101),
                "?specialtyId=0", "?clinicId=-1", "?specialtyId=oops"))
            assertThat(request("GET", "/api/v1/doctors" + query, null, patient).statusCode()).as(query).isEqualTo(400);
        assertThat(request("GET", "/api/v1/doctors/0", null, patient).statusCode()).isEqualTo(400);
        assertThat(request("GET", "/api/v1/doctors/999", null, patient).statusCode()).isEqualTo(404);
        assertThat(request("GET", "/api/v1/clinics?size=0", null, patient).statusCode()).isEqualTo(400);
    }
}
