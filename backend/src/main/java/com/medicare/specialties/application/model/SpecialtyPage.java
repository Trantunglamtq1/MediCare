package com.medicare.specialties.application.model;
import java.util.List;
import com.medicare.specialties.domain.Specialty;
public record SpecialtyPage(List<Specialty> items,int page,int size,long total) {
 public SpecialtyPage { items=List.copyOf(items); }
}
