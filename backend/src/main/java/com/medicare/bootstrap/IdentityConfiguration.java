package com.medicare.bootstrap;

import com.medicare.identity.application.port.out.*;
import com.medicare.identity.application.usecase.*;
import com.medicare.identity.adapter.out.persistence.PersistentLoginThrottle;
import com.medicare.identity.adapter.out.security.*;
import com.medicare.identity.infrastructure.SpringTransactions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.JsonParser;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.*;

@Configuration(proxyBeanMethods=false)
@EntityScan({"com.medicare.identity.adapter.out.persistence","com.medicare.specialties.adapter.out.persistence","com.medicare.doctors.adapter.out.persistence"})
public class IdentityConfiguration {
    @Bean Jackson2ObjectMapperBuilderCustomizer boundedIdentityJson() {
        return builder->builder.featuresToDisable(com.fasterxml.jackson.databind.MapperFeature.ALLOW_COERCION_OF_SCALARS,
                com.fasterxml.jackson.databind.DeserializationFeature.ACCEPT_FLOAT_AS_INT).postConfigurer(mapper->{
            mapper.getFactory().setStreamReadConstraints(StreamReadConstraints.builder()
                    .maxStringLength(1024).maxNestingDepth(16).maxNumberLength(20).build());
            mapper.getFactory().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
        });
    }
    @Bean Clock identityClock() { return Clock.systemUTC(); }
    @Bean PasswordHasher passwordHasher() { return new Pbkdf2PasswordHasher(); }
    @Bean TokenProvider tokenProvider() { return new SecureTokenProvider(); }
    @Bean Transactions identityTransactions(PlatformTransactionManager manager) { return new SpringTransactions(new TransactionTemplate(manager)); }
    @Bean LoginThrottle loginThrottle(JdbcTemplate jdbc,PlatformTransactionManager manager,TokenProvider tokens,Clock clock) {
        return new PersistentLoginThrottle(jdbc,new TransactionTemplate(manager),tokens,clock);
    }
    @Bean RegisterPatient registerPatient(AccountRepository accounts,PasswordHasher passwords,Transactions tx,AuditTrail audit,Clock clock) {
        return new RegisterPatient(accounts,passwords,tx,audit,clock);
    }
    @Bean Login login(AccountRepository accounts,SessionRepository sessions,PasswordHasher passwords,TokenProvider tokens,LoginThrottle throttle,
                      Transactions tx,AuditTrail audit,Clock clock,@Value("${medicare.identity.session-ttl-seconds}") long seconds) {
        return new Login(accounts,sessions,passwords,tokens,throttle,tx,audit,clock,Duration.ofSeconds(seconds));
    }
    @Bean Authenticate authenticate(AccountRepository accounts,SessionRepository sessions,TokenProvider tokens,Clock clock) {
        return new Authenticate(accounts,sessions,tokens,clock);
    }
    @Bean Logout logout(SessionRepository sessions,AuditTrail audit,Transactions tx,Clock clock) { return new Logout(sessions,audit,tx,clock); }
    @Bean BootstrapAdmin bootstrapAdmin(AccountRepository accounts,PasswordHasher passwords,Transactions tx,AuditTrail audit,Clock clock) {
        return new BootstrapAdmin(accounts,passwords,tx,audit,clock);
    }
    @Bean ApplicationRunner bootstrapIdentity(BootstrapAdmin bootstrap,
            @Value("${medicare.identity.bootstrap.enabled}") boolean enabled,
            @Value("${medicare.identity.bootstrap.email}") String email,
            @Value("${medicare.identity.bootstrap.password}") String password,
            @Value("${medicare.identity.bootstrap.name}") String name) {
        return args->{ if(enabled) bootstrap.execute(email,name,password); };
    }
}
