package com.medicare.specialties;
import com.medicare.bootstrap.MedicareApplication;
import com.medicare.identity.application.port.out.*;
import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import java.net.*;
import java.net.http.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
class SpecialtyHttpTests {
 @TempDir Path temp;
 ServletWebServerApplicationContext app;
 JdbcTemplate jdbc;String admin,doctor,patient;
 final ObjectMapper mapper=new ObjectMapper();
 final String route="/api/v1/admin/specialties";
 @BeforeEach void start() throws Exception {
  app=(ServletWebServerApplicationContext)new SpringApplicationBuilder(MedicareApplication.class).run("--server.port=0",
   "--medicare.database-path="+temp.resolve("specialties.sqlite"),"--logging.level.root=ERROR","--spring.main.banner-mode=off");
  jdbc=app.getBean(JdbcTemplate.class);
  var repository=app.getBean(AccountRepository.class);var tx=app.getBean(Transactions.class);
  String hash=app.getBean(PasswordHasher.class).hash("Synthetic-password-123");
  for(String role:List.of("admin","doctor","patient")) tx.required(()->repository.create(role+"@example.com",role,hash,role,System.currentTimeMillis()/1000));
  admin=login("admin");doctor=login("doctor");patient=login("patient");
 }
 @AfterEach void stop() { if(app!=null) app.close(); }
 String login(String role) throws Exception {
  var result=request("POST","/api/v1/auth/login","{\"email\":\""+role+"@example.com\",\"password\":\"Synthetic-password-123\"}",null);
  assertThat(result.statusCode()).as(result.body()).isEqualTo(200);return mapper.readTree(result.body()).get("token").asText();
 }
 HttpResponse<String> request(String method,String path,String body,String token) throws Exception {
  try(var client=HttpClient.newHttpClient()) {
   var builder=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+app.getWebServer().getPort()+path));
   if(token!=null) builder.header("Authorization","Bearer "+token);
   if(body!=null) builder.header("Content-Type","application/json");
   return client.send(builder.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
  }
 }
 JsonNode json(HttpResponse<String> result,int expected) throws Exception { assertThat(result.statusCode()).as(result.body()).isEqualTo(expected);return mapper.readTree(result.body()); }
 long create(String code) throws Exception { return json(request("POST",route,"{\"code\":\""+code+"\",\"name\":\"Specialty\"}",admin),201).get("id").asLong(); }
 long count(String sql) { return jdbc.queryForObject(sql,Long.class); }
 @Test void crudPaginationPatchAndAudit() throws Exception {
  assertThat(json(request("GET",route,null,admin),200).get("total").asLong()).isZero();
  long first=create(" card "),second=create("DERM"),third=create("NEURO");
  var page=json(request("GET",route+"?page=1&size=1",null,admin),200);
  assertThat(page.get("total").asLong()).isEqualTo(3);assertThat(page.get("items").get(0).get("id").asLong()).isEqualTo(second);
  assertThat(json(request("GET",route+"?page=9&size=2",null,admin),200).get("items").isEmpty()).isTrue();
  var changed=json(request("PATCH",route+"/"+first,"{\"name\":\" New Name \"}",admin),200);
  assertThat(changed.get("name").asText()).isEqualTo("New Name");assertThat(changed.get("code").asText()).isEqualTo("CARD");
  var recoded=json(request("PATCH",route+"/"+first,"{\"code\":\"new_code\"}",admin),200);
  assertThat(recoded.get("name").asText()).isEqualTo("New Name");assertThat(recoded.get("code").asText()).isEqualTo("NEW_CODE");
  assertThat(request("DELETE",route+"/"+third,null,admin).statusCode()).isEqualTo(204);
  assertThat(request("DELETE",route+"/"+third,null,admin).statusCode()).isEqualTo(404);
  assertThat(count("select count(*) from audit_logs where entity_type='specialty'")).isEqualTo(6);
  assertThat(count("select count(*) from specialties")).isEqualTo(2);
 }
 @Test void deniesAllOperationsForWrongRolesAndMissingSession() throws Exception {
  for(String token:Arrays.asList(null,doctor,patient)) for(String method:List.of("GET","POST","PATCH","DELETE")) {
   String path=route+(Set.of("PATCH","DELETE").contains(method)?"/1":"");
   assertThat(request(method,path,Set.of("POST","PATCH").contains(method)?"{\"code\":\"A\",\"name\":\"A\"}":null,token).statusCode()).isEqualTo(token==null?401:403);
  }
  assertThat(count("select count(*) from specialties")).isZero();
 }
 @Test void invalidInputAndConflictsAreSanitizedAndDoNotWrite() throws Exception {
  long id=create("CARD");create("OTHER");
  for(String body:List.of("{}","null","[]","{\"code\":\"A\",\"name\":1}","{\"code\":\"A\",\"name\":\"A\",\"id\":1}","{\"code\":\"A\",\"name\":null}"))
   assertThat(request("POST",route,body,admin).statusCode()).as(body).isEqualTo(400);
  assertThat(request("POST",route,"{\"code\":\" card \",\"name\":\"Duplicate\"}",admin).statusCode()).isEqualTo(409);
  assertThat(request("PATCH",route+"/"+id,"{\"code\":\"other\"}",admin).statusCode()).isEqualTo(409);
  for(String body:List.of("{}","null","[]","{","{\"name\":null}","{\"role\":\"admin\"}","{\"code\":\"1BAD\"}","{\"name\":\" \"}"))
   assertThat(request("PATCH",route+"/"+id,body,admin).statusCode()).as(body).isEqualTo(400);
  for(String query:List.of("?page=-1","?size=0","?size=101","?page=1000001","?page=abc","?page=999999999999"))
   assertThat(request("GET",route+query,null,admin).statusCode()).as(query).isEqualTo(400);
  for(String invalid:List.of("0","-1","bad","999999999999999999999999")) assertThat(request("DELETE",route+"/"+invalid,null,admin).statusCode()).isEqualTo(400);
  assertThat(request("PATCH",route+"/999999","{\"name\":\"Missing\"}",admin).statusCode()).isEqualTo(404);
  jdbc.update("insert into specialties(code,name) values(' legacy ','Legacy')");
  assertThat(request("POST",route,"{\"code\":\"LEGACY\",\"name\":\"Conflict\"}",admin).statusCode()).isEqualTo(409);
  assertThat(count("select count(*) from audit_logs where entity_type='specialty'")).isEqualTo(2);
 }
 @Test void referencedDeleteAndAuditFailureRollBackAllMutations() throws Exception {
  long id=create("USED");
  jdbc.update("insert into doctors(user_id,license_number) select id,'SYNTHETIC-LICENSE' from users where email='doctor@example.com'");
  jdbc.update("insert into doctor_specialties(doctor_id,specialty_id) select id,? from doctors",id);
  var denied=request("DELETE",route+"/"+id,null,admin);
  assertThat(denied.statusCode()).isEqualTo(409);assertThat(denied.body()).contains("SPECIALTY_IN_USE").doesNotContain("SQL","FOREIGN");
  assertThat(count("select count(*) from doctor_specialties")).isEqualTo(1);
  long unused=create("UNUSED");
  jdbc.execute("create trigger reject_specialty_audit before insert on audit_logs when new.entity_type='specialty' begin select raise(ABORT,'synthetic failure');end");
  for(String method:List.of("POST","PATCH","DELETE")) {
   String path=route+(method.equals("POST")?"":"/"+unused);
   var failed=request(method,path,method.equals("DELETE")?null:"{\"code\":\"FAIL\",\"name\":\"Changed\"}",admin);
   assertThat(failed.statusCode()).as(failed.body()).isEqualTo(500);assertThat(failed.body()).doesNotContain("synthetic","SQL","audit_logs");
  }
  assertThat(count("select count(*) from specialties")).isEqualTo(2);
  assertThat(jdbc.queryForObject("select code from specialties where id=?",String.class,unused)).isEqualTo("UNUSED");
  assertThat(count("select count(*) from audit_logs where entity_type='specialty'")).isEqualTo(2);
 }
 @Test void concurrentDuplicateCreatesExactlyOneRowAndOneAudit() throws Exception {
  try(var executor=Executors.newFixedThreadPool(2)) {
   var gate=new CountDownLatch(1);
   Callable<Integer> work=()->{gate.await();return request("POST",route,"{\"code\":\"RACE\",\"name\":\"Race\"}",admin).statusCode();};
   var a=executor.submit(work);var b=executor.submit(work);gate.countDown();
   assertThat(List.of(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS))).containsExactlyInAnyOrder(201,409);
  }
  assertThat(count("select count(*) from specialties")).isEqualTo(1);
  assertThat(count("select count(*) from audit_logs where entity_type='specialty'")).isEqualTo(1);
 }
}
