package com.medicare.doctors.adapter.out.persistence;
import jakarta.persistence.*;
@Entity @Table(name="doctor_clinics")
public class DoctorAssignmentEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(name="doctor_id",nullable=false) public long doctorId;
 @Column(name="clinic_id",nullable=false) public long clinicId;
 @Column(name="is_active",nullable=false) public int active=1;
}
