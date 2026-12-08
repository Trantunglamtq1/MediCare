package com.medicare.specialties.application.port.out;
public interface SpecialtyAudit { void append(long actor,String action,long specialtyId); }
