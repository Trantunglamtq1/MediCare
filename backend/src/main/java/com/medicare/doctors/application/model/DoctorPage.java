package com.medicare.doctors.application.model;
import java.util.List;
public record DoctorPage(List<DoctorView> items,int page,int size,long total){public DoctorPage{items=List.copyOf(items);}}
