package com.medicare.specialties.application.port.out;
import com.medicare.specialties.domain.Specialty;
import com.medicare.specialties.application.model.SpecialtyPage;
import java.util.Optional;
public interface SpecialtyRepository {
 SpecialtyPage list(int page,int size);
 Optional<Specialty> find(long id);
 boolean codeExists(String code,long excludingId);
 Specialty create(String code,String name);
 Specialty update(Specialty specialty);
 boolean referenced(long id);
 void delete(long id);
}
