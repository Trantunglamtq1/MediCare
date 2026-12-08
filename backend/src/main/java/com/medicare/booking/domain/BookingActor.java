package com.medicare.booking.domain; import java.util.Set;
public record BookingActor(long id,Set<String> roles){public BookingActor{roles=Set.copyOf(roles);}public boolean isPatientOnly(){return id>0&&roles.equals(Set.of("patient"));}}
