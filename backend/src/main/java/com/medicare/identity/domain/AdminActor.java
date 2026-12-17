package com.medicare.identity.domain;
import java.util.Set;
public record AdminActor(long id,Set<String> roles) {
 public AdminActor { roles=Set.copyOf(roles); }
 public boolean isAdmin() { return id>0 && roles.contains("admin"); }
}
