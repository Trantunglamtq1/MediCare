package com.medicare.discovery;
import com.medicare.discovery.application.model.*;
import com.medicare.discovery.application.port.out.DiscoveryRepository;
import com.medicare.discovery.application.usecase.*;
import com.medicare.discovery.domain.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DiscoveryUseCaseTests {
    final DiscoveryRepository repo = mock(DiscoveryRepository.class);
    final SearchActor patient = new SearchActor(7, Set.of("patient"));
    @Test void allUseCasesRequireExclusivePatientRoleBeforeDataAccess() {
        for (Set<String> roles : List.of(Set.of("admin"), Set.of("doctor"), Set.of("patient", "admin"))) {
            var actor = new SearchActor(8, roles);
            assertThatThrownBy(() -> new ListPublicSpecialties(repo).execute(actor, 0, 20, "")).hasMessage("FORBIDDEN");
            assertThatThrownBy(() -> new ListPublicClinics(repo).execute(actor, 0, 20, "")).hasMessage("FORBIDDEN");
            assertThatThrownBy(() -> new SearchDoctors(repo).execute(actor, 0, 20, "", null, null)).hasMessage("FORBIDDEN");
            assertThatThrownBy(() -> new GetPublicDoctor(repo).execute(actor, 1)).hasMessage("FORBIDDEN");
        }
        verifyNoInteractions(repo);
    }
    @Test void doctorSearchForwardsNormalizedCombinedFilters() {
        when(repo.doctors(1, 10, "Alice", 2L, 3L)).thenReturn(new SearchPage<>(List.of(), 1, 10, 0));
        new SearchDoctors(repo).execute(patient, 1, 10, " Alice ", 2L, 3L);
        verify(repo).doctors(1, 10, "Alice", 2L, 3L);
    }
    @Test void invalidBoundsAndIdsNeverReachRepository() {
        assertThatThrownBy(() -> new ListPublicSpecialties(repo).execute(patient, -1, 20, "")).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> new ListPublicClinics(repo).execute(patient, 0, 101, "")).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> new SearchDoctors(repo).execute(patient, 0, 20, "", 0L, null)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> new GetPublicDoctor(repo).execute(patient, 0)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> new SearchDoctors(repo).execute(patient, 0, 20, "x".repeat(101), null, null)).hasMessage("INVALID_INPUT");
        verifyNoInteractions(repo);
    }
    @Test void missingDoctorIsNotFoundAndCatalogQueryTrims() {
        assertThatThrownBy(() -> new GetPublicDoctor(repo).execute(patient, 9)).hasMessage("DOCTOR_NOT_FOUND");
        new ListPublicSpecialties(repo).execute(patient, 0, 20, " Cardio ");
        new ListPublicClinics(repo).execute(patient, 0, 20, " East ");
        verify(repo).specialties(0, 20, "Cardio");
        verify(repo).clinics(0, 20, "East");
    }
}
