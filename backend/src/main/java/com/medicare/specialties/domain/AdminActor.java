package com.medicare.specialties.domain;
import java.util.Set;
public record AdminActor(long id, Set<String> roles) {
 public AdminActor { roles=Set.copyOf(roles); }
 public void requireAdmin() { if(id<=0 || !roles.contains("admin")) throw new SpecialtyFailure("FORBIDDEN"); }
}
