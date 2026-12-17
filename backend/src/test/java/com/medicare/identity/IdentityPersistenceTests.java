package com.medicare.identity;

import com.medicare.bootstrap.MedicareApplication;
import com.medicare.identity.application.port.out.*;
import com.medicare.identity.adapter.out.persistence.PersistentLoginThrottle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.nio.file.Path;
import java.time.*;
import static org.assertj.core.api.Assertions.*;

class IdentityPersistenceTests {
    @TempDir Path temp;
    @Test void realJpaContractPreserves64BitValuesAndRollsBackSessionWithAudit() {
        try(var app=new SpringApplicationBuilder(MedicareApplication.class).run("--server.port=0",
                "--medicare.database-path="+temp.resolve("contract.sqlite"),"--logging.level.root=ERROR","--spring.main.banner-mode=off")) {
            var accounts=app.getBean(AccountRepository.class);var sessions=app.getBean(SessionRepository.class);
            var audit=app.getBean(AuditTrail.class);var tx=app.getBean(Transactions.class);var jdbc=app.getBean(JdbcTemplate.class);
            jdbc.update("insert into users(id,email,full_name,password_hash,status,created_at) values(4000000001,'wide@example.com','Wide',?,'active',4500000000)","h".repeat(64));
            jdbc.update("insert into user_roles(user_id,role_id) select 4000000001,id from roles where code='patient'");
            var account=accounts.findById(4000000001L).orElseThrow();
            assertThat(account.id()).isEqualTo(4000000001L);assertThat(account.roles()).containsExactly("patient");
            var created=Instant.ofEpochSecond(4500000000L);
            var session=tx.required(()->sessions.create(account.id(),"a".repeat(64),created,created.plusSeconds(300)));
            assertThat(sessions.findByDigest("a".repeat(64)).orElseThrow()).isEqualTo(session);
            jdbc.execute("create trigger reject_audit before insert on audit_logs begin select raise(ABORT,'synthetic audit failure'); end");
            assertThatThrownBy(()->tx.required(()->{
                sessions.create(account.id(),"b".repeat(64),created,created.plusSeconds(300));
                audit.append(account.id(),"LOGIN","2");return null;
            })).isInstanceOf(RuntimeException.class);
            assertThat(sessions.findByDigest("b".repeat(64))).isEmpty();
            assertThat(jdbc.queryForObject("select count(*) from refresh_sessions",Long.class)).isEqualTo(1);
            assertThatThrownBy(()->tx.required(()->sessions.create(999,"c".repeat(64),created,created.plusSeconds(300))))
                    .isInstanceOf(RuntimeException.class);
        }
    }
    @Test void throttleExactWindowBoundaryAndGlobalLimitContract() {
        try(var app=new SpringApplicationBuilder(MedicareApplication.class).run("--server.port=0",
                "--medicare.database-path="+temp.resolve("limit.sqlite"),"--logging.level.root=ERROR","--spring.main.banner-mode=off")) {
            var jdbc=app.getBean(JdbcTemplate.class);var manager=app.getBean(PlatformTransactionManager.class);
            var tokens=app.getBean(TokenProvider.class);Instant now=Instant.ofEpochSecond(4500000000L);
            var limiter=new PersistentLoginThrottle(jdbc,new TransactionTemplate(manager),tokens,Clock.fixed(now,ZoneOffset.UTC));
            for(int i=0;i<5;i++) limiter.reserve("patient@example.com");
            assertThatThrownBy(()->limiter.reserve("patient@example.com")).hasMessage("LOGIN_LIMITED");
            var atBoundary=new PersistentLoginThrottle(jdbc,new TransactionTemplate(manager),tokens,Clock.fixed(now.plusSeconds(900),ZoneOffset.UTC));
            assertThatCode(()->atBoundary.reserve("patient@example.com")).doesNotThrowAnyException();
            assertThat(jdbc.queryForObject("select attempts from login_attempts where attempt_key='global'",Integer.class)).isEqualTo(1);
            jdbc.update("update login_attempts set attempts=1000 where attempt_key='global'");
            assertThatThrownBy(()->atBoundary.reserve("unseen@example.com")).hasMessage("LOGIN_LIMITED");
            assertThat(jdbc.queryForObject("select count(*) from login_attempts",Integer.class)).isEqualTo(2);
        }
    }
}
