package com.medicare.discovery.application.usecase;
import com.medicare.discovery.application.model.*;
import com.medicare.discovery.application.port.out.DiscoveryRepository;
import com.medicare.discovery.domain.*;
public final class ListPublicClinics {
    private final DiscoveryRepository repo;
    public ListPublicClinics(DiscoveryRepository repo) { this.repo = repo; }
    public SearchPage<ClinicSummary> execute(SearchActor actor, int page, int size, String query) {
        DiscoveryRules.patient(actor); DiscoveryRules.page(page, size);
        return repo.clinics(page, size, DiscoveryRules.query(query));
    }
}
