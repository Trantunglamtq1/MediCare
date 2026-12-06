package com.medicare.discovery.application.port.out;
import com.medicare.discovery.application.model.*;
import java.util.Optional;
public interface DiscoveryRepository {
    SearchPage<SpecialtySummary> specialties(int page, int size, String query);
    SearchPage<ClinicSummary> clinics(int page, int size, String query);
    SearchPage<DoctorSummary> doctors(int page, int size, String query, Long specialtyId, Long clinicId);
    Optional<DoctorSummary> doctor(long id);
}
