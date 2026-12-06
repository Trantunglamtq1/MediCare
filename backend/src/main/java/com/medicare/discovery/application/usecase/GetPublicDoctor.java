package com.medicare.discovery.application.usecase;
import com.medicare.discovery.application.model.DoctorSummary;
import com.medicare.discovery.application.port.out.DiscoveryRepository;
import com.medicare.discovery.domain.*;
public final class GetPublicDoctor {
    private final DiscoveryRepository repo;
    public GetPublicDoctor(DiscoveryRepository repo) { this.repo = repo; }
    public DoctorSummary execute(SearchActor actor, long id) {
        DiscoveryRules.patient(actor); DiscoveryRules.id(id);
        return repo.doctor(id).orElseThrow(() -> new DiscoveryFailure("DOCTOR_NOT_FOUND"));
    }
}
