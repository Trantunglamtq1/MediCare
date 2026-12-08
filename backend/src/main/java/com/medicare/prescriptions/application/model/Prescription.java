package com.medicare.prescriptions.application.model;
import java.util.List;
public record Prescription(long id,String code,long encounterId,long patientId,String status,long version,String notes,List<Item> items){
 public record Item(long id,long medicationId,String medicationCode,String medicationName,String doseText,String route,String frequencyText,int durationDays,long quantity,String instructions){}
}
