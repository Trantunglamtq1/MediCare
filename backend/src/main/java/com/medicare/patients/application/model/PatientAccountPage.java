package com.medicare.patients.application.model;
import java.util.List;
public record PatientAccountPage(List<PatientAccountView> items,int page,int size,long total){public PatientAccountPage{items=List.copyOf(items);}}
