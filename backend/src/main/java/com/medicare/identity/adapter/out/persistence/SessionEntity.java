package com.medicare.identity.adapter.out.persistence;

import jakarta.persistence.*;

@Entity @Table(name="refresh_sessions")
public class SessionEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(name="user_id",nullable=false) public long userId;
    @Column(name="token_digest",nullable=false) public String digest;
    @Column(name="created_at",nullable=false) public long createdAt;
    @Column(name="expires_at",nullable=false) public long expiresAt;
    @Column(name="revoked_at") public Long revokedAt;
}
