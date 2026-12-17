package com.medicare.identity.adapter.out.persistence;

import jakarta.persistence.*;

@Entity @Table(name="audit_logs")
public class AuditEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(name="actor_user_id") public Long actorId;
    @Column(nullable=false) public String action;
    @Column(name="entity_type",nullable=false) public String entityType="identity";
    @Column(name="entity_key",nullable=false) public String entityKey;
    @Column(nullable=false) public String summary="Identity lifecycle event";
    @Column(name="created_at",nullable=false) public long createdAt;
}
