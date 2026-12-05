package com.medicare.doctors.domain;
import com.medicare.identity.domain.AdminActor;
import java.util.*;
public final class DoctorRules {
 private DoctorRules(){}
 public static void admin(AdminActor actor){if(actor==null || !actor.isAdmin()) throw new DoctorFailure("FORBIDDEN");}
 public static void id(long id){if(id<=0)throw new DoctorFailure("INVALID_INPUT");}
 public static String text(String value,int max,boolean nullable){
  if(value==null){if(nullable)return null;throw new DoctorFailure("INVALID_INPUT");}
  String result=value.trim();if(result.length()>max || (!nullable && result.isEmpty()) || result.codePoints().anyMatch(Character::isISOControl))throw new DoctorFailure("INVALID_INPUT");return result;
 }
 public static String license(String value){String raw=text(value,64,false);if(!raw.matches("[A-Za-z0-9][A-Za-z0-9._/-]{0,63}"))throw new DoctorFailure("INVALID_INPUT");return raw.toUpperCase(Locale.ROOT);}
 public static List<Long> selection(List<Long> ids){
  if(ids==null || ids.isEmpty() || ids.size()>50 || ids.stream().anyMatch(i->i==null || i<=0) || new HashSet<>(ids).size()!=ids.size())throw new DoctorFailure("INVALID_INPUT");return List.copyOf(ids);
 }
 public static void status(String status){if(!Set.of("active","disabled").contains(status==null?"":status))throw new DoctorFailure("INVALID_INPUT");}
}
