package com.medicare.doctors.application.port.out;
public interface DoctorAudit{void append(long actor,String action,long id);}
