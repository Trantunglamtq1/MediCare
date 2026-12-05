package com.medicare.doctors.application.model;
import java.util.List;
import com.medicare.doctors.domain.DoctorRules;
import com.medicare.identity.domain.Credentials;
public record DoctorDraft(String email,String fullName,String password,String phone,String licenseNumber,String biography,List<Long> specialtyIds,List<Long> clinicIds){
 public DoctorDraft {
  email=Credentials.email(email);fullName=DoctorRules.text(fullName,120,false);Credentials.password(password,true);
  phone=DoctorRules.text(phone,30,true);licenseNumber=DoctorRules.license(licenseNumber);biography=DoctorRules.text(biography,1000,true);
  specialtyIds=DoctorRules.selection(specialtyIds);clinicIds=DoctorRules.selection(clinicIds);
 }
 @Override public String toString(){return "DoctorDraft[redacted]";}
}
