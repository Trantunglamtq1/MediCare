package com.medicare.doctors.application.usecase;
import com.medicare.doctors.application.model.*;
import com.medicare.doctors.application.port.out.*;
import com.medicare.doctors.domain.*;
import com.medicare.identity.domain.AdminActor;
public final class GetDoctor{
 private final DoctorRepository repo;private final DoctorTransactions tx;
 public GetDoctor(DoctorRepository repo,DoctorTransactions tx){this.repo=repo;this.tx=tx;}
 public DoctorView execute(AdminActor actor,long id){DoctorRules.admin(actor);DoctorRules.id(id);return tx.required(()->repo.find(id).orElseThrow(()->new DoctorFailure("DOCTOR_NOT_FOUND")));}
}
