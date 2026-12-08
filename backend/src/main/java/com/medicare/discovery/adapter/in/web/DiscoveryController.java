package com.medicare.discovery.adapter.in.web;

import com.medicare.discovery.application.model.*;
import com.medicare.discovery.application.usecase.*;
import com.medicare.discovery.domain.SearchActor;
import com.medicare.identity.application.model.SessionIdentity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1")
public class DiscoveryController {
    private final ListPublicSpecialties specialties; private final ListPublicClinics clinics;
    private final SearchDoctors doctors; private final GetPublicDoctor doctor;
    public DiscoveryController(ListPublicSpecialties specialties, ListPublicClinics clinics,
                               SearchDoctors doctors, GetPublicDoctor doctor) {
        this.specialties = specialties; this.clinics = clinics; this.doctors = doctors; this.doctor = doctor;
    }
    public record PageResponse<T>(List<T> items, int page, int size, long total) {
        static <T> PageResponse<T> of(SearchPage<T> result) {
            return new PageResponse<>(result.items(), result.page(), result.size(), result.total());
        }
    }
    public record SpecialtyResponse(long id, String code, String name) {
        static SpecialtyResponse of(SpecialtySummary value) { return new SpecialtyResponse(value.id(), value.code(), value.name()); }
    }
    public record ClinicResponse(long id, String code, String name, String address, String timezone) {
        static ClinicResponse of(ClinicSummary value) {
            return new ClinicResponse(value.id(), value.code(), value.name(), value.address(), value.timezone());
        }
    }
    public record DoctorResponse(long id, String fullName, String licenseNumber, String biography,
                                 List<Long> specialtyIds, List<Long> clinicIds) {
        static DoctorResponse of(DoctorSummary value) {
            return new DoctorResponse(value.id(), value.fullName(), value.licenseNumber(), value.biography(),
                    value.specialtyIds(), value.clinicIds());
        }
    }
    private SearchActor actor(SessionIdentity identity) { return new SearchActor(identity.id(), identity.roles()); }
    @GetMapping("/specialties") public PageResponse<SpecialtyResponse> specialties(@AuthenticationPrincipal SessionIdentity identity,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String q) {
        var result = specialties.execute(actor(identity), page, size, q);
        return new PageResponse<>(result.items().stream().map(SpecialtyResponse::of).toList(), result.page(), result.size(), result.total());
    }
    @GetMapping("/clinics") public PageResponse<ClinicResponse> clinics(@AuthenticationPrincipal SessionIdentity identity,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String q) {
        var result = clinics.execute(actor(identity), page, size, q);
        return new PageResponse<>(result.items().stream().map(ClinicResponse::of).toList(), result.page(), result.size(), result.total());
    }
    @GetMapping("/doctors") public PageResponse<DoctorResponse> doctors(@AuthenticationPrincipal SessionIdentity identity,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String q, @RequestParam(required = false) Long specialtyId,
            @RequestParam(required = false) Long clinicId) {
        var result = doctors.execute(actor(identity), page, size, q, specialtyId, clinicId);
        return new PageResponse<>(result.items().stream().map(DoctorResponse::of).toList(), result.page(), result.size(), result.total());
    }
    @GetMapping("/doctors/{id}") public DoctorResponse doctor(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id) {
        return DoctorResponse.of(doctor.execute(actor(identity), id));
    }
}
