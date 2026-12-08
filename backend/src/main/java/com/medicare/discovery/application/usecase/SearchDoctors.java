package com.medicare.discovery.application.usecase;
import com.medicare.discovery.application.model.*;
import com.medicare.discovery.application.port.out.DiscoveryRepository;
import com.medicare.discovery.domain.*;
public final class SearchDoctors {
    private final DiscoveryRepository repo;
    public SearchDoctors(DiscoveryRepository repo) { this.repo = repo; }
    public SearchPage<DoctorSummary> execute(SearchActor actor, int page, int size, String query,
                                             Long specialtyId, Long clinicId) {
        DiscoveryRules.patient(actor); DiscoveryRules.page(page, size);
        DiscoveryRules.optionalId(specialtyId); DiscoveryRules.optionalId(clinicId);
        return repo.doctors(page, size, DiscoveryRules.query(query), specialtyId, clinicId);
    }
}
