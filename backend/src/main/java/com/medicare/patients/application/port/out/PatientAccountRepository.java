package com.medicare.patients.application.port.out;
import com.medicare.patients.application.model.*;
import java.util.Optional;
public interface PatientAccountRepository{
 PatientAccountPage list(int page,int size,String query,String status);
 Optional<PatientAccountView> find(long accountId);
}
