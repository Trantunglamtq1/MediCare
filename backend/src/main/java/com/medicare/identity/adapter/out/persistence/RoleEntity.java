package com.medicare.identity.adapter.out.persistence;

import jakarta.persistence.*;

@Entity @Table(name="roles")
public class RoleEntity {
    @Id public Long id;
    @Column(nullable=false) public String code;
    @Column(nullable=false) public String name;
}
