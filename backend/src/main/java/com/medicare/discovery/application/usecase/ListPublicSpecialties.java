package com.medicare.discovery.application.usecase;
import com.medicare.discovery.application.model.*;
import com.medicare.discovery.application.port.out.DiscoveryRepository;
import com.medicare.discovery.domain.*;
public final class ListPublicSpecialties {
    private final DiscoveryRepository repo;
    public ListPublicSpecialties(DiscoveryRepository repo) { this.repo = repo; }
    public SearchPage<SpecialtySummary> execute(SearchActor actor, int page, int size, String query) {
        DiscoveryRules.patient(actor); DiscoveryRules.page(page, size);
        return repo.specialties(page, size, DiscoveryRules.query(query));
    }
}
