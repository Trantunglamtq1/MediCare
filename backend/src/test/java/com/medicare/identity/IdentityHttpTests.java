package com.medicare.identity;

import com.medicare.bootstrap.MedicareApplication;
import com.medicare.identity.application.port.out.*;
import com.medicare.identity.application.usecase.*;
import com.medicare.identity.domain.*;
import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

class IdentityHttpTests {
    @TempDir Path temp;
    static final String PASSWORD="Synthetic-pass-12345";
    final ObjectMapper mapper=new ObjectMapper();
    ServletWebServerApplicationContext start(Path file,String... args) {
        var options=new ArrayList<>(List.of("--server.port=0","--medicare.database-path="+file,
                "--spring.main.banner-mode=off","--logging.level.root=ERROR"));
        options.addAll(List.of(args));
        return (ServletWebServerApplicationContext)new SpringApplicationBuilder(MedicareApplication.class,RoleFixture.class).run(options.toArray(String[]::new));
    }
    @RestController public static class RoleFixture {
        @GetMapping({"/api/v1/admin/probe","/api/v1/doctor/probe","/api/v1/patient/probe"})
        public Map<String,String> probe() { return Map.of("status","ok"); }
    }
    HttpResponse<String> request(ServletWebServerApplicationContext app,String method,String route,String body,String token) throws Exception {
        try(var client=HttpClient.newHttpClient()) {
            var request=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+app.getWebServer().getPort()+route));
            if(token!=null) request.header("Authorization","Bearer "+token);
            if(body!=null) request.header("Content-Type","application/json");
            request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body));
            return client.send(request.build(),HttpResponse.BodyHandlers.ofString());
        }
    }
    String registration(String email) throws Exception { return mapper.writeValueAsString(Map.of("email",email,"fullName","Synthetic Patient","password",PASSWORD)); }
    String login(ServletWebServerApplicationContext app,String email) throws Exception {
        var response=request(app,"POST","/api/v1/auth/login",mapper.writeValueAsString(Map.of("email",email,"password",PASSWORD)),null);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
        assertThat(response.headers().allValues("Set-Cookie")).isEmpty();
        return mapper.readTree(response.body()).get("token").asText();
    }
    long scalar(JdbcTemplate jdbc,String sql) { return jdbc.queryForObject(sql,Long.class); }

    @Test void registrationRejectsEscalationDuplicatesAndInvalidPayloads() throws Exception {
        try(var app=start(temp.resolve("register.sqlite"))) {
            var response=request(app,"POST","/api/v1/auth/register",registration(" Test@Example.COM "),null);
            assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
            assertThat(response.body()).contains("test@example.com","patient").doesNotContain("password","hash","token");
            assertThat(request(app,"POST","/api/v1/auth/register",registration("test@example.com"),null).statusCode()).isEqualTo(409);
            for(String body:List.of(registration("role@example.com").replace("}",",\"role\":\"admin\"}"),"{}","{","null",
                    "{\"email\":\"bad\",\"fullName\":\"Name\",\"password\":\"short\"}",
                    registration("long@example.com").replace("Synthetic Patient","x".repeat(2000)),
                    "{\"email\":\"first@example.com\",\"email\":\"second@example.com\"}",registration("extra@example.com")+" {}"))
                assertThat(request(app,"POST","/api/v1/auth/register",body,null).statusCode()).as(body).isEqualTo(400);
            var jdbc=app.getBean(JdbcTemplate.class);
            assertThat(scalar(jdbc,"select count(*) from users")).isEqualTo(1);
            assertThat(scalar(jdbc,"select count(*) from patients")).isEqualTo(1);
            assertThat(scalar(jdbc,"select count(*) from refresh_sessions")).isZero();
            assertThat(scalar(jdbc,"select count(*) from audit_logs where action='REGISTER'")).isEqualTo(1);
        }
    }
    @Test void threeRolesAuthenticationAuthorizationLiveRolesAndDisabledAccount() throws Exception {
        try(var app=start(temp.resolve("roles.sqlite"))) {
            var store=app.getBean(AccountRepository.class);var tx=app.getBean(Transactions.class);var passwords=app.getBean(PasswordHasher.class);
            String hash=passwords.hash(PASSWORD);
            for(String role:List.of("admin","doctor","patient")) {
                tx.required(()->store.create(role+"@example.com",role,hash,role,System.currentTimeMillis()/1000));
                String token=login(app,role+"@example.com");
                var me=request(app,"GET","/api/v1/auth/me",null,token);
                assertThat(me.statusCode()).isEqualTo(200); assertThat(me.body()).contains(role).doesNotContain("hash","sessionId");
                for(String target:List.of("admin","doctor","patient"))
                    assertThat(request(app,"GET","/api/v1/"+target+"/probe",null,token).statusCode()).isEqualTo(role.equals(target)?200:403);
            }
            assertThat(request(app,"GET","/api/v1/auth/me",null,null).statusCode()).isEqualTo(401);
            assertThat(request(app,"GET","/api/v1/auth/me",null,"bad").statusCode()).isEqualTo(401);
            assertThat(request(app,"GET","/api/v1/unknown",null,null).statusCode()).isEqualTo(401);
            String patient=login(app,"patient@example.com");
            assertThat(request(app,"GET","/api/v1/unknown",null,patient).statusCode()).isEqualTo(404);
            var jdbc=app.getBean(JdbcTemplate.class);
            jdbc.update("update user_roles set role_id=(select id from roles where code='doctor') where user_id=(select id from users where email='patient@example.com')");
            assertThat(request(app,"GET","/api/v1/doctor/probe",null,patient).statusCode()).isEqualTo(200);
            assertThat(request(app,"GET","/api/v1/patient/probe",null,patient).statusCode()).isEqualTo(403);
            jdbc.update("update users set status='disabled' where email='patient@example.com'");
            assertThat(request(app,"GET","/api/v1/auth/me",null,patient).statusCode()).isEqualTo(401);
            var failed=request(app,"POST","/api/v1/auth/login",mapper.writeValueAsString(Map.of("email","patient@example.com","password",PASSWORD)),null);
            var unknown=request(app,"POST","/api/v1/auth/login",mapper.writeValueAsString(Map.of("email","missing@example.com","password",PASSWORD)),null);
            assertThat(failed.statusCode()).isEqualTo(401); assertThat(failed.body()).isEqualTo(unknown.body());
            for(String role:List.of("staff","pharmacist")) {
                tx.required(()->store.create(role+"@example.com",role,hash,role,System.currentTimeMillis()/1000));
                assertThat(request(app,"POST","/api/v1/auth/login",mapper.writeValueAsString(Map.of("email",role+"@example.com","password",PASSWORD)),null).statusCode()).isEqualTo(401);
            }
            jdbc.update("update users set password_hash=? where email='doctor@example.com'","malformed-legacy-hash-123456789");
            assertThat(request(app,"POST","/api/v1/auth/login",mapper.writeValueAsString(Map.of("email","doctor@example.com","password",PASSWORD)),null).statusCode()).isEqualTo(401);
        }
    }
    @Test void logoutOnlyCurrentSessionExpiryAndPersistenceAcrossRestart() throws Exception {
        Path file=temp.resolve("sessions.sqlite");String first,second;
        try(var app=start(file)) {
            request(app,"POST","/api/v1/auth/register",registration("sessions@example.com"),null);
            first=login(app,"sessions@example.com");second=login(app,"sessions@example.com");
            assertThat(request(app,"POST","/api/v1/auth/logout",null,first).statusCode()).isEqualTo(204);
            assertThat(request(app,"GET","/api/v1/auth/me",null,first).statusCode()).isEqualTo(401);
            assertThat(request(app,"GET","/api/v1/auth/me",null,second).statusCode()).isEqualTo(200);
            String digest=app.getBean(JdbcTemplate.class).queryForObject("select token_digest from refresh_sessions order by id desc limit 1",String.class);
            assertThat(digest).isNotEqualTo(second).matches("[0-9a-f]{64}");
        }
        try(var app=start(file)) {
            assertThat(request(app,"GET","/api/v1/auth/me",null,first).statusCode()).isEqualTo(401);
            assertThat(request(app,"GET","/api/v1/auth/me",null,second).statusCode()).isEqualTo(200);
            var jdbc=app.getBean(JdbcTemplate.class);
            jdbc.update("update refresh_sessions set created_at=created_at-100,expires_at=created_at-1 where revoked_at is null");
            assertThat(request(app,"GET","/api/v1/auth/me",null,second).statusCode()).isEqualTo(401);
            assertThat(scalar(jdbc,"select count(*) from audit_logs where action='LOGOUT'")).isEqualTo(1);
        }
    }
    @Test void rateLimitPersistsAndWindowExpiresAndGlobalCapBoundsKeys() throws Exception {
        Path file=temp.resolve("throttle.sqlite");
        String body=mapper.writeValueAsString(Map.of("email","missing@example.com","password",PASSWORD));
        try(var app=start(file)) {
            for(int i=0;i<5;i++) assertThat(request(app,"POST","/api/v1/auth/login",body,null).statusCode()).isEqualTo(401);
            var limited=request(app,"POST","/api/v1/auth/login",body,null);
            assertThat(limited.statusCode()).isEqualTo(429);assertThat(Long.parseLong(limited.headers().firstValue("Retry-After").orElseThrow())).isBetween(1L,900L);
        }
        try(var app=start(file)) {
            assertThat(request(app,"POST","/api/v1/auth/login",body,null).statusCode()).isEqualTo(429);
            var jdbc=app.getBean(JdbcTemplate.class);
            jdbc.update("update login_attempts set started_at=started_at-901");
            assertThat(request(app,"POST","/api/v1/auth/login",body,null).statusCode()).isEqualTo(401);
            jdbc.update("update login_attempts set attempts=1000 where attempt_key='global'");
            long before=scalar(jdbc,"select count(*) from login_attempts");
            assertThat(request(app,"POST","/api/v1/auth/login",body.replace("missing@","another@"),null).statusCode()).isEqualTo(429);
            assertThat(scalar(jdbc,"select count(*) from login_attempts")).isEqualTo(before);
        }
    }
    @Test void bootstrapIsOptInIdempotentAndNeverPromotesExistingAccount() throws Exception {
        Path file=temp.resolve("admin.sqlite");
        String[] args={"--medicare.identity.bootstrap.enabled=true","--medicare.identity.bootstrap.email=admin@example.com",
                "--medicare.identity.bootstrap.password="+PASSWORD};
        try(var app=start(file,args)) {
            assertThat(login(app,"admin@example.com")).isNotBlank();
            assertThat(scalar(app.getBean(JdbcTemplate.class),"select count(*) from patients")).isZero();
        }
        String[] changed=args.clone();changed[2]="--medicare.identity.bootstrap.password=Different-password-123";
        try(var app=start(file,changed)) {
            assertThat(login(app,"admin@example.com")).isNotBlank();
            assertThat(scalar(app.getBean(JdbcTemplate.class),"select count(*) from audit_logs where action='BOOTSTRAP_ADMIN'")).isEqualTo(1);
        }
        Path conflict=temp.resolve("conflict.sqlite");
        try(var app=start(conflict)) { request(app,"POST","/api/v1/auth/register",registration("admin@example.com"),null); }
        assertThatThrownBy(()->{try(var ignored=start(conflict,args)) {}}).hasMessage("BOOTSTRAP_CONFLICT");
        assertThatThrownBy(()->{try(var ignored=start(temp.resolve("invalid-bootstrap.sqlite"),"--medicare.identity.bootstrap.enabled=true")) {}})
                .hasMessage("INVALID_INPUT");
    }
    @Test void registrationRollbackAuditAndConcurrentDuplicateHaveNoPartialState() throws Exception {
        try(var app=start(temp.resolve("atomic.sqlite"))) {
            var jdbc=app.getBean(JdbcTemplate.class);
            jdbc.execute("create trigger reject_profile before insert on patients begin select raise(ABORT,'synthetic profile failure'); end");
            var failed=request(app,"POST","/api/v1/auth/register",registration("fail@example.com"),null);
            assertThat(failed.statusCode()).isEqualTo(500);assertThat(failed.body()).doesNotContain("synthetic","SQL","patients");
            assertThat(scalar(jdbc,"select count(*) from users")).isZero();assertThat(scalar(jdbc,"select count(*) from audit_logs")).isZero();
            jdbc.execute("drop trigger reject_profile");
            String body=registration("race@example.com");
            try(var executor=Executors.newFixedThreadPool(2)) {
                var gate=new CountDownLatch(1);
                Callable<Integer> create=()->{gate.await();return request(app,"POST","/api/v1/auth/register",body,null).statusCode();};
                var a=executor.submit(create);var b=executor.submit(create);gate.countDown();
                assertThat(List.of(a.get(40,TimeUnit.SECONDS),b.get(40,TimeUnit.SECONDS))).containsExactlyInAnyOrder(201,409);
            }
            assertThat(scalar(jdbc,"select count(*) from users")).isEqualTo(1);
            assertThat(scalar(jdbc,"select count(*) from patients")).isEqualTo(1);
            assertThat(scalar(jdbc,"select count(*) from user_roles")).isEqualTo(1);
            assertThat(scalar(jdbc,"select count(*) from audit_logs")).isEqualTo(1);
        }
    }
}
