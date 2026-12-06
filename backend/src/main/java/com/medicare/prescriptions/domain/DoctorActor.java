package com.medicare.prescriptions.domain;
import java.util.Set;
public record DoctorActor(long id, Set<String> roles){ public DoctorActor{roles=Set.copyOf(roles);} public boolean valid(){return id>0&&roles.equals(Set.of("doctor"));} }
