package com.medicare.identity.adapter.out.persistence;

import jakarta.persistence.*;

@Entity @Table(name="patients")
public class PatientEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false) public String code;
    @Column(name="user_id") public Long userId;
    @Column(name="full_name",nullable=false) public String fullName;
    @Column(nullable=false) public String sex="unknown";
    @Column(name="created_at",nullable=false) public long createdAt;
}
