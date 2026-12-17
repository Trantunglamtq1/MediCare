package com.medicare.patients.domain;
import com.medicare.identity.domain.AdminActor;
import java.util.Set;
public final class PatientAccountRules {
 private PatientAccountRules(){}
 public static void admin(AdminActor actor){if(actor==null || !actor.isAdmin())throw new PatientAccountFailure("FORBIDDEN");}
 public static void id(long id){if(id<=0)throw new PatientAccountFailure("INVALID_INPUT");}
 public static void status(String status){if(!Set.of("active","disabled").contains(status==null?"":status))throw new PatientAccountFailure("INVALID_INPUT");}
}
