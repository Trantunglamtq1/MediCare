package com.medicare.patients.application.model;
import java.util.Set;
public record OwnProfilePatch(Set<String> fields, String fullName, String birthDate, String sex, String phone, String address) {
    public OwnProfilePatch { fields = Set.copyOf(fields); }
    @Override public String toString() { return "OwnProfilePatch[redacted]"; }
}
