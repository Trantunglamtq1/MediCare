package com.medicare.specialties.domain;
public final class SpecialtyFailure extends RuntimeException {
 public SpecialtyFailure(String code) { super(code); }
}
