package com.medicare.identity.adapter.out.persistence;

import jakarta.persistence.*;
import java.util.*;

@Entity @Table(name="users")
public class AccountEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false) public String email;
    @Column(name="full_name",nullable=false) public String fullName;
    @Column(name="password_hash") public String passwordHash;
    public String phone;
    @Column(nullable=false) public String status;
    @Column(name="created_at",nullable=false) public long createdAt;
    @ManyToMany(fetch=FetchType.EAGER)
    @JoinTable(name="user_roles",joinColumns=@JoinColumn(name="user_id"),inverseJoinColumns=@JoinColumn(name="role_id"))
    public Set<RoleEntity> roles=new HashSet<>();
}
