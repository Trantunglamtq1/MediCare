package com.medicare.specialties.adapter.in.web;
import com.medicare.specialties.domain.*;
import com.medicare.specialties.application.model.SpecialtyPage;
import com.medicare.specialties.application.usecase.*;
import com.medicare.identity.application.model.SessionIdentity;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.Set;
@RestController @RequestMapping("/api/v1/admin/specialties")
public class SpecialtyController {
 private final ListSpecialties list;private final CreateSpecialty create;private final UpdateSpecialty update;private final DeleteSpecialty delete;
 public SpecialtyController(ListSpecialties list,CreateSpecialty create,UpdateSpecialty update,DeleteSpecialty delete) {
  this.list=list;this.create=create;this.update=update;this.delete=delete;
 }
 public record SpecialtyView(long id,String code,String name) {
  static SpecialtyView of(Specialty s) { return new SpecialtyView(s.id(),s.code(),s.name()); }
 }
 public record PageView(java.util.List<SpecialtyView> items,int page,int size,long total) {}
 private AdminActor actor(SessionIdentity identity) { return new AdminActor(identity.id(),identity.roles()); }
 @GetMapping public PageView list(@AuthenticationPrincipal SessionIdentity identity,
   @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
  SpecialtyPage result=list.execute(actor(identity),page,size);
  return new PageView(result.items().stream().map(SpecialtyView::of).toList(),result.page(),result.size(),result.total());
 }
 @PostMapping public ResponseEntity<SpecialtyView> create(@AuthenticationPrincipal SessionIdentity identity,@RequestBody JsonNode request) {
  validate(request);
  if(!request.has("code") || !request.has("name")) throw new SpecialtyFailure("INVALID_INPUT");
  var result=create.execute(actor(identity),request.get("code").textValue(),request.get("name").textValue());
  return ResponseEntity.created(URI.create("/api/v1/admin/specialties/"+result.id())).body(SpecialtyView.of(result));
 }
 @PatchMapping("/{id}") public SpecialtyView update(@AuthenticationPrincipal SessionIdentity identity,@PathVariable long id,@RequestBody JsonNode request) {
  validate(request);
  return SpecialtyView.of(update.execute(actor(identity),id,request.has("code")?request.get("code").textValue():null,request.has("name")?request.get("name").textValue():null));
 }
 private void validate(JsonNode request) {
  if(!request.isObject() || request.isEmpty()) throw new SpecialtyFailure("INVALID_INPUT");
  request.fieldNames().forEachRemaining(field->{if(!Set.of("code","name").contains(field) || !request.get(field).isTextual()) throw new SpecialtyFailure("INVALID_INPUT");});
 }
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@AuthenticationPrincipal SessionIdentity identity,@PathVariable long id) {
  delete.execute(actor(identity),id);
 }
}
