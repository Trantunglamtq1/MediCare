package com.medicare.doctors.application.model;
import java.util.*;
import com.medicare.doctors.domain.*;
public record DoctorPatch(Set<String> fields,String fullName,String phone,String licenseNumber,String biography,List<Long> specialtyIds,List<Long> clinicIds){
 public DoctorPatch {
  fields=Set.copyOf(fields);
  if(fields.isEmpty() || !Set.of("fullName","phone","licenseNumber","biography","specialtyIds","clinicIds").containsAll(fields))throw new DoctorFailure("INVALID_INPUT");
  if(fields.contains("fullName"))fullName=DoctorRules.text(fullName,120,false);
  if(fields.contains("phone"))phone=DoctorRules.text(phone,30,true);
  if(fields.contains("licenseNumber"))licenseNumber=DoctorRules.license(licenseNumber);
  if(fields.contains("biography"))biography=DoctorRules.text(biography,1000,true);
  if(fields.contains("specialtyIds"))specialtyIds=DoctorRules.selection(specialtyIds);
  if(fields.contains("clinicIds"))clinicIds=DoctorRules.selection(clinicIds);
 }
 public boolean has(String field){return fields.contains(field);}
}
