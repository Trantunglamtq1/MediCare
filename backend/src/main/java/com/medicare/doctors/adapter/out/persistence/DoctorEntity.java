package com.medicare.doctors.adapter.out.persistence;
import jakarta.persistence.*;
@Entity @Table(name="doctors")
public class DoctorEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(name="user_id",nullable=false) public long userId;
 @Column(name="license_number",nullable=false) public String license;
 public String biography;
 @Column(name="is_active",nullable=false) public int active=1;
}
