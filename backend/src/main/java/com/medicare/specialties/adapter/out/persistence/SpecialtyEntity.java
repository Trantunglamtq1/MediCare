package com.medicare.specialties.adapter.out.persistence;
import jakarta.persistence.*;
@Entity @Table(name="specialties")
public class SpecialtyEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public String code;
 @Column(nullable=false) public String name;
}
