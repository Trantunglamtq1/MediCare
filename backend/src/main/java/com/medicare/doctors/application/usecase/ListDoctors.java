package com.medicare.doctors.application.usecase;
import com.medicare.doctors.application.model.*;
import com.medicare.doctors.application.port.out.*;
import com.medicare.doctors.domain.*;
import com.medicare.identity.domain.AdminActor;
public final class ListDoctors{
 private final DoctorRepository repo;private final DoctorTransactions tx;
 public ListDoctors(DoctorRepository repo,DoctorTransactions tx){this.repo=repo;this.tx=tx;}
 public DoctorPage execute(AdminActor actor,int page,int size,String query,String status,Long specialtyId){
  DoctorRules.admin(actor);if(page<0 || page>1000000 || size<1 || size>100)throw new DoctorFailure("INVALID_INPUT");
  String q=DoctorRules.text(query==null?"":query,100,true);if(status!=null)DoctorRules.status(status);if(specialtyId!=null)DoctorRules.id(specialtyId);
  return tx.required(()->repo.list(page,size,q,status,specialtyId));
 }
}
