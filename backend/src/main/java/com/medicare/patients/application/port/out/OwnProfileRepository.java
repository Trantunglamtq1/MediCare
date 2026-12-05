package com.medicare.patients.application.port.out;
import com.medicare.patients.application.model.OwnProfileView;
import java.util.Optional;
public interface OwnProfileRepository {
    Optional<OwnProfileView> findByAccountId(long accountId);
    void update(long accountId, String name, String birthDate, String sex, String phone, String address);
}
