package com.medicare.doctors.application.port.out;
import com.medicare.doctors.application.model.*;
import java.util.*;
public interface DoctorRepository {
 DoctorPage list(int page,int size,String query,String status,Long specialtyId);
 Optional<DoctorView> find(long id);
 boolean licenseExists(String license,long exceptId);
 void validateReferences(List<Long> specialties,List<Long> clinics);
 long create(long userId,DoctorDraft draft);
 void update(long id,String license,String biography,List<Long> specialties,List<Long> clinics);
 void setActive(long id,boolean active);
}
