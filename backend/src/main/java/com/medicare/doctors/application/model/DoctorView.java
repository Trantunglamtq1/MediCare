package com.medicare.doctors.application.model;
import java.util.List;
public record DoctorView(long id,long userId,String email,String fullName,String phone,String status,String licenseNumber,String biography,List<Long> specialtyIds,List<Long> clinicIds){
 public DoctorView {specialtyIds=List.copyOf(specialtyIds);clinicIds=List.copyOf(clinicIds);}
}
