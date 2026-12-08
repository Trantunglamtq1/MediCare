package com.medicare.discovery.application.model;
import java.util.List;
public record DoctorSummary(long id, String fullName, String licenseNumber, String biography,
                            List<Long> specialtyIds, List<Long> clinicIds) {
    public DoctorSummary { specialtyIds = List.copyOf(specialtyIds); clinicIds = List.copyOf(clinicIds); }
}
