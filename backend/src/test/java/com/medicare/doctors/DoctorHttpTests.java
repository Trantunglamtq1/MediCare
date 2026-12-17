package com.medicare.doctors;
import com.medicare.bootstrap.MedicareApplication;
import com.medicare.identity.application.port.out.*;
import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import java.net.*;import java.net.http.*;import java.nio.file.Path;import java.util.*;import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
public class DoctorHttpTests {
 @TempDir Path temp;ServletWebServerApplicationContext app;JdbcTemplate jdbc;String admin,patient;final ObjectMapper mapper=new ObjectMapper();final String route="/api/v1/admin/doctors";final String password="Synthetic-password-123";
 @BeforeEach void start()throws Exception{
  app=(ServletWebServerApplicationContext)new SpringApplicationBuilder(MedicareApplication.class).run("--server.port=0","--medicare.database-path="+temp.resolve("doctors.sqlite"),"--logging.level.root=ERROR","--spring.main.banner-mode=off");jdbc=app.getBean(JdbcTemplate.class);
  var accounts=app.getBean(AccountRepository.class);var tx=app.getBean(Transactions.class);String hash=app.getBean(PasswordHasher.class).hash(password);
  for(String role:List.of("admin","patient"))tx.required(()->accounts.create(role+"@example.com",role,hash,role,System.currentTimeMillis()/1000));
  admin=login("admin@example.com");patient=login("patient@example.com");
  jdbc.update("insert into clinics(id,code,name) values(1,'C1','Clinic1'),(2,'C2','Clinic2')");jdbc.update("insert into specialties(id,code,name) values(1,'S1','Specialty1'),(2,'S2','Specialty2')");
 }
 @AfterEach void stop(){if(app!=null)app.close();}
 HttpResponse<String> request(String method,String path,Object body,String token)throws Exception{
  try(var client=HttpClient.newHttpClient()){var builder=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+app.getWebServer().getPort()+path));if(token!=null)builder.header("Authorization","Bearer "+token);if(body!=null)builder.header("Content-Type","application/json");return client.send(builder.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body instanceof String?(String)body:mapper.writeValueAsString(body))).build(),HttpResponse.BodyHandlers.ofString());}
 }
 JsonNode json(HttpResponse<String> response,int status)throws Exception{assertThat(response.statusCode()).as(response.body()).isEqualTo(status);return mapper.readTree(response.body());}
 String login(String email)throws Exception{return json(request("POST","/api/v1/auth/login",Map.of("email",email,"password",password),null),200).get("token").asText();}
 Map<String,Object> draft(String email,String license){return new HashMap<>(Map.of("email",email,"fullName","Synthetic Doctor","password",password,"licenseNumber",license,"specialtyIds",List.of(1),"clinicIds",List.of(1)));}
 JsonNode create(String email,String license)throws Exception{return json(request("POST",route,draft(email,license),admin),201);}
 long count(String sql){return jdbc.queryForObject(sql,Long.class);}
 @Test void createFilterDetailPatchAndHistorySafeAssignments()throws Exception{
  var doctor=create("doctor@example.com","lic-1");long id=doctor.get("id").asLong();
  assertThat(doctor.toString()).doesNotContain("password","hash","token","roles");assertThat(doctor.get("licenseNumber").asText()).isEqualTo("LIC-1");
  assertThat(login("doctor@example.com")).isNotBlank();
  create("other@example.com","LIC-2");
  assertThat(json(request("GET",route+"?size=1&page=1",null,admin),200).get("items").size()).isEqualTo(1);
  assertThat(json(request("GET",route+"?q=LIC-1&specialtyId=1&status=active",null,admin),200).get("total").asLong()).isEqualTo(1);
  assertThat(json(request("GET",route+"?page=50",null,admin),200).get("items").isEmpty()).isTrue();
  long assignment=jdbc.queryForObject("select id from doctor_clinics where doctor_id=?",Long.class,id);
  jdbc.update("insert into doctor_shifts(assignment_id,starts_at,ends_at) values(?,1800000000,1800020000)",assignment);
  var updated=json(request("PATCH",route+"/"+id,Map.of("fullName","Changed","clinicIds",List.of(2),"specialtyIds",List.of(2)),admin),200);
  assertThat(updated.get("fullName").asText()).isEqualTo("Changed");assertThat(updated.get("email").asText()).isEqualTo("doctor@example.com");
  assertThat(jdbc.queryForObject("select is_active from doctor_clinics where id=?",Integer.class,assignment)).isZero();
  assertThat(count("select count(*) from doctor_shifts")).isEqualTo(1);
  json(request("PATCH",route+"/"+id,Map.of("clinicIds",List.of(1)),admin),200);
  assertThat(jdbc.queryForObject("select id from doctor_clinics where doctor_id=? and clinic_id=1",Long.class,id)).isEqualTo(assignment);
  assertThat(json(request("GET",route+"/"+id,null,admin),200).get("specialtyIds").get(0).asLong()).isEqualTo(2);
 }
 @Test void conflictsInvalidReferencesStrictInputAndNoPartialWrites()throws Exception{
  create("doctor@example.com","L1");
  assertThat(request("POST",route,draft("doctor@example.com","L2"),admin).statusCode()).isEqualTo(409);
  assertThat(request("POST",route,draft("second@example.com","l1"),admin).statusCode()).isEqualTo(409);
  for(String field:List.of("specialtyIds","clinicIds")){var body=draft("missing@example.com","MISSING");body.put(field,List.of(999));assertThat(request("POST",route,body,admin).statusCode()).isEqualTo(409);}
  jdbc.update("update clinics set is_active=0 where id=2");var inactive=draft("inactive@example.com","INACTIVE");inactive.put("clinicIds",List.of(2));assertThat(request("POST",route,inactive,admin).statusCode()).isEqualTo(409);
  for(String body:List.of("{}","{\"fullName\":null}","{\"role\":\"admin\"}","{\"email\":\"x@example.com\"}","{\"clinicIds\":null}","{\"specialtyIds\":[]}","{\"clinicIds\":[1,1]}"))assertThat(request("PATCH",route+"/1",body,admin).statusCode()).as(body).isEqualTo(400);
  var escalation=draft("evil@example.com","EVIL");escalation.put("roles",List.of("admin"));assertThat(request("POST",route,escalation,admin).statusCode()).isEqualTo(400);
  var badType=draft("bad@example.com","BAD");badType.put("clinicIds",List.of(1.5));assertThat(request("POST",route,badType,admin).statusCode()).isEqualTo(400);
  assertThat(count("select count(*) from doctors")).isEqualTo(1);assertThat(count("select count(*) from users")).isEqualTo(3);
  assertThat(request("GET",route+"/999",null,admin).statusCode()).isEqualTo(404);
  for(String query:List.of("?size=101","?page=-1","?status=bad","?specialtyId=0","?page=bad"))assertThat(request("GET",route+query,null,admin).statusCode()).isEqualTo(400);
 }
 @Test void disableRevokesSessionsBlocksNewBookingsAndPreservesHistory()throws Exception{
  long id=create("doctor@example.com","L1").get("id").asLong();String token=login("doctor@example.com");
  jdbc.update("insert into patients(id,code,full_name) values(1,'P1','Patient')");long assignment=jdbc.queryForObject("select id from doctor_clinics where doctor_id=?",Long.class,id);
  jdbc.update("insert into doctor_shifts(id,assignment_id,starts_at,ends_at) values(1,?,1800000000,1800020000)",assignment);
  jdbc.update("insert into appointments(id,code,patient_id,shift_id,starts_at,ends_at,status) values(1,'OLD',1,1,1800000000,1800001800,'completed')");
  jdbc.update("insert into encounters(appointment_id,patient_id,chief_complaint) values(1,1,'Synthetic history')");
  json(request("PATCH",route+"/"+id+"/status",Map.of("status","disabled"),admin),200);
  assertThat(request("GET","/api/v1/auth/me",null,token).statusCode()).isEqualTo(401);
  assertThat(request("POST","/api/v1/auth/login",Map.of("email","doctor@example.com","password",password),null).statusCode()).isEqualTo(401);
  assertThat(count("select count(*) from refresh_sessions where user_id=(select user_id from doctors where id="+id+") and revoked_at is null")).isZero();
  assertThatThrownBy(()->jdbc.update("insert into appointments(code,patient_id,shift_id,starts_at,ends_at) values('NEW',1,1,1800003600,1800005400)")).isInstanceOf(RuntimeException.class);
  assertThat(count("select count(*) from appointments")).isEqualTo(1);assertThat(count("select count(*) from encounters")).isEqualTo(1);
  jdbc.update("update appointments set reason='Historical processing retained' where id=1");
  json(request("PATCH",route+"/"+id+"/status",Map.of("status","active"),admin),200);
  assertThat(request("GET","/api/v1/auth/me",null,token).statusCode()).isEqualTo(401);assertThat(login("doctor@example.com")).isNotBlank();
  assertThat(jdbc.update("insert into appointments(code,patient_id,shift_id,starts_at,ends_at) values('NEW2',1,1,1800003600,1800005400)")).isEqualTo(1);
 }
 @Test void auditFailureRollsBackCreateEditAndDisable()throws Exception{
  long id=create("doctor@example.com","L1").get("id").asLong();String token=login("doctor@example.com");
  jdbc.execute("create trigger reject_doctor_audit before insert on audit_logs when new.entity_type='doctor' begin select raise(ABORT,'synthetic audit failure');end");
  for(var response:List.of(request("POST",route,draft("failed@example.com","FAIL"),admin),request("PATCH",route+"/"+id,Map.of("fullName","Failed","clinicIds",List.of(2)),admin),request("PATCH",route+"/"+id+"/status",Map.of("status","disabled"),admin))){assertThat(response.statusCode()).as(response.body()).isEqualTo(500);assertThat(response.body()).doesNotContain("synthetic","SQL","hash");}
  assertThat(count("select count(*) from doctors")).isEqualTo(1);assertThat(count("select count(*) from users")).isEqualTo(3);
  assertThat(json(request("GET",route+"/"+id,null,admin),200).get("fullName").asText()).isEqualTo("Synthetic Doctor");
  assertThat(count("select count(*) from doctor_clinics where is_active=1 and clinic_id=1")).isEqualTo(1);
  assertThat(request("GET","/api/v1/auth/me",null,token).statusCode()).isEqualTo(200);
 }
 @Test void wrongRolesCannotUseAnyDoctorRouteAndRaceCreatesOne()throws Exception{
  long id=create("doctor@example.com","L1").get("id").asLong();String doctor=login("doctor@example.com");
  for(String token:Arrays.asList(null,patient,doctor))for(String path:List.of(route,route+"/"+id,route+"/"+id+"/status")){String method=path.endsWith("status")?"PATCH":"GET";assertThat(request(method,path,method.equals("PATCH")?Map.of("status","disabled"):null,token).statusCode()).isEqualTo(token==null?401:403);}
  assertThat(request("POST",route,draft("evil@example.com","EVIL"),patient).statusCode()).isEqualTo(403);
  assertThat(request("PATCH",route+"/"+id,Map.of("fullName","Evil"),doctor).statusCode()).isEqualTo(403);
  try(var executor=Executors.newFixedThreadPool(2)){var gate=new CountDownLatch(1);Callable<Integer> task=()->{gate.await();return request("POST",route,draft("race@example.com","RACE"),admin).statusCode();};var a=executor.submit(task);var b=executor.submit(task);gate.countDown();assertThat(List.of(a.get(40,TimeUnit.SECONDS),b.get(40,TimeUnit.SECONDS))).containsExactlyInAnyOrder(201,409);}
  assertThat(count("select count(*) from doctors")).isEqualTo(2);
 }
}
