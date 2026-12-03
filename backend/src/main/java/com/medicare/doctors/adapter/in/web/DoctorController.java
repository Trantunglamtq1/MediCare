package com.medicare.doctors.adapter.in.web;
import com.medicare.doctors.application.model.*;
import com.medicare.doctors.application.usecase.*;
import com.medicare.doctors.domain.DoctorFailure;
import com.medicare.identity.domain.AdminActor;
import com.medicare.identity.application.model.SessionIdentity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.annotation.JsonCreator;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.*;
@RestController @RequestMapping("/api/v1/admin/doctors")
public class DoctorController {
 private final ListDoctors list;private final GetDoctor get;private final CreateDoctor create;private final UpdateDoctor update;private final SetDoctorStatus status;
 public DoctorController(ListDoctors list,GetDoctor get,CreateDoctor create,UpdateDoctor update,SetDoctorStatus status){this.list=list;this.get=get;this.create=create;this.update=update;this.status=status;}
 public record CreateRequest(String email,String fullName,String password,String phone,String licenseNumber,String biography,List<Long> specialtyIds,List<Long> clinicIds){@Override public String toString(){return "CreateDoctorRequest[redacted]";}}
 public record StatusRequest(String status){@Override public String toString(){return "DoctorStatusRequest[redacted]";}}
 public record PatchRequest(JsonNode value){
  @JsonCreator(mode=JsonCreator.Mode.DELEGATING) public PatchRequest(JsonNode value){this.value=value;}
  @Override public String toString(){return "DoctorPatchRequest[redacted]";}
 }
 public record DoctorResponse(long id,long userId,String email,String fullName,String phone,String status,String licenseNumber,String biography,List<Long> specialtyIds,List<Long> clinicIds){
  static DoctorResponse of(DoctorView d){return new DoctorResponse(d.id(),d.userId(),d.email(),d.fullName(),d.phone(),d.status(),d.licenseNumber(),d.biography(),d.specialtyIds(),d.clinicIds());}
 }
 public record PageResponse(List<DoctorResponse> items,int page,int size,long total){}
 private AdminActor actor(SessionIdentity identity){return new AdminActor(identity.id(),identity.roles());}
 @GetMapping public PageResponse list(@AuthenticationPrincipal SessionIdentity actor,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,@RequestParam(defaultValue="")String q,@RequestParam(required=false)String status,@RequestParam(required=false)Long specialtyId){var result=list.execute(actor(actor),page,size,q,status,specialtyId);return new PageResponse(result.items().stream().map(DoctorResponse::of).toList(),result.page(),result.size(),result.total());}
 @GetMapping("/{id}") public DoctorResponse get(@AuthenticationPrincipal SessionIdentity actor,@PathVariable long id){return DoctorResponse.of(get.execute(actor(actor),id));}
 @PostMapping public ResponseEntity<DoctorResponse> create(@AuthenticationPrincipal SessionIdentity actor,@RequestBody CreateRequest body){
  var result=create.execute(actor(actor),new DoctorDraft(body.email(),body.fullName(),body.password(),body.phone(),body.licenseNumber(),body.biography(),body.specialtyIds(),body.clinicIds()));
  return ResponseEntity.created(URI.create("/api/v1/admin/doctors/"+result.id())).body(DoctorResponse.of(result));
 }
 @PatchMapping("/{id}") public DoctorResponse update(@AuthenticationPrincipal SessionIdentity actor,@PathVariable long id,@RequestBody PatchRequest body){
  JsonNode node=body.value();if(node==null || !node.isObject())throw new DoctorFailure("INVALID_INPUT");Set<String> fields=new HashSet<>();node.fieldNames().forEachRemaining(fields::add);
  var patch=new DoctorPatch(fields,text(node,"fullName"),text(node,"phone"),text(node,"licenseNumber"),text(node,"biography"),ids(node,"specialtyIds"),ids(node,"clinicIds"));
  return DoctorResponse.of(update.execute(actor(actor),id,patch));
 }
 private String text(JsonNode node,String field){if(!node.has(field) || node.get(field).isNull())return null;if(!node.get(field).isTextual())throw new DoctorFailure("INVALID_INPUT");return node.get(field).textValue();}
 private List<Long> ids(JsonNode node,String field){if(!node.has(field))return null;var value=node.get(field);if(!value.isArray())throw new DoctorFailure("INVALID_INPUT");List<Long> ids=new ArrayList<>();for(JsonNode id:value){if(!id.isIntegralNumber() || !id.canConvertToLong())throw new DoctorFailure("INVALID_INPUT");ids.add(id.longValue());}return ids;}
 @PatchMapping("/{id}/status") public DoctorResponse status(@AuthenticationPrincipal SessionIdentity actor,@PathVariable long id,@RequestBody StatusRequest body){return DoctorResponse.of(status.execute(actor(actor),id,body.status()));}
}
