package com.medicare.identity.adapter.out.persistence;

import com.medicare.identity.application.model.StoredSession;
import com.medicare.identity.application.port.out.*;
import com.medicare.identity.domain.*;
import jakarta.persistence.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Repository @Transactional(readOnly=true)
public class JpaIdentityStore implements AccountRepository, SessionRepository, AuditTrail {
    @PersistenceContext private EntityManager em;
    private final Clock clock;
    public JpaIdentityStore(Clock clock) { this.clock=clock; }
    @Override public Optional<Account> findByEmail(String email) {
        return em.createQuery("select u from AccountEntity u where lower(u.email)=:email",AccountEntity.class)
                .setParameter("email",email).getResultStream().findFirst().map(this::account);
    }
    @Override public Optional<Account> findById(long id) { return Optional.ofNullable(em.find(AccountEntity.class,id)).map(this::account); }
    @Override public boolean hasAdmin() {
        return em.createQuery("select count(u) from AccountEntity u join u.roles r where r.code='admin'",Long.class).getSingleResult()>0;
    }
    @Override @Transactional public Account create(String email,String name,String hash,String role,long createdAt) {
        AccountEntity entity=new AccountEntity(); entity.email=email; entity.fullName=name; entity.passwordHash=hash;
        entity.status="active"; entity.createdAt=createdAt;
        entity.roles.add(em.createQuery("select r from RoleEntity r where r.code=:code",RoleEntity.class).setParameter("code",role).getSingleResult());
        em.persist(entity); em.flush(); return account(entity);
    }
    @Override @Transactional public void createOwnProfile(Account account) {
        PatientEntity profile=new PatientEntity(); profile.userId=account.id(); profile.code="PT-"+UUID.randomUUID();
        profile.fullName=account.fullName(); profile.createdAt=clock.instant().getEpochSecond(); em.persist(profile); em.flush();
    }
    @Override @Transactional public StoredSession create(long userId,String digest,Instant createdAt,Instant expiresAt) {
        SessionEntity entity=new SessionEntity(); entity.userId=userId; entity.digest=digest;
        entity.createdAt=createdAt.getEpochSecond(); entity.expiresAt=expiresAt.getEpochSecond(); em.persist(entity); em.flush(); return session(entity);
    }
    @Override public Optional<StoredSession> findByDigest(String digest) {
        return em.createQuery("select s from SessionEntity s where s.digest=:digest",SessionEntity.class)
                .setParameter("digest",digest).getResultStream().findFirst().map(this::session);
    }
    @Override @Transactional public boolean revoke(long sessionId,long userId,Instant now) {
        return em.createQuery("update SessionEntity s set s.revokedAt=:now where s.id=:id and s.userId=:userId and s.revokedAt is null and s.expiresAt>:now")
                .setParameter("now",now.getEpochSecond()).setParameter("id",sessionId).setParameter("userId",userId).executeUpdate()==1;
    }
    @Override @Transactional public void append(long actorId,String action,String key) {
        AuditEntity event=new AuditEntity(); event.actorId=actorId; event.action=action; event.entityKey=key;
        event.createdAt=clock.instant().getEpochSecond(); em.persist(event); em.flush();
    }
    private Account account(AccountEntity e) {
        return new Account(e.id,e.email,e.fullName,e.passwordHash,e.status,e.roles.stream().map(r->r.code).collect(Collectors.toSet()));
    }
    private StoredSession session(SessionEntity e) {
        return new StoredSession(e.id,e.userId,Instant.ofEpochSecond(e.expiresAt),e.revokedAt==null?null:Instant.ofEpochSecond(e.revokedAt));
    }
}
