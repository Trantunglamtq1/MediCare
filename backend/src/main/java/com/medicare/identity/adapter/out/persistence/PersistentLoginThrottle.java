package com.medicare.identity.adapter.out.persistence;

import com.medicare.identity.application.port.out.*;
import com.medicare.identity.domain.IdentityFailure;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Clock;

/** One backend instance; reservation transaction commits independently of credential verification. */
public final class PersistentLoginThrottle implements LoginThrottle {
    private final JdbcTemplate jdbc; private final TransactionTemplate transactions; private final TokenProvider tokens; private final Clock clock;
    public PersistentLoginThrottle(JdbcTemplate jdbc,TransactionTemplate transactions,TokenProvider tokens,Clock clock) {
        this.jdbc=jdbc; this.transactions=transactions; this.tokens=tokens; this.clock=clock;
    }
    @Override public synchronized void reserve(String email) {
        long now=clock.instant().getEpochSecond(); String key=tokens.digest(email);
        Long retry=transactions.execute(status->{
            jdbc.update("DELETE FROM login_attempts WHERE started_at<=?",now-900);
            long limited=Math.max(retry(key,5,now),retry("global",1000,now));
            if(limited>0) return limited;
            increment(key,now); increment("global",now); return 0L;
        });
        if(retry!=null && retry>0) throw new IdentityFailure("LOGIN_LIMITED",retry);
    }
    private long retry(String key,int limit,long now) {
        return jdbc.query("SELECT started_at,attempts FROM login_attempts WHERE attempt_key=?",rs->{
            if(!rs.next() || rs.getLong(2)<limit) return 0L;
            return Math.max(1,rs.getLong(1)+900-now);
        },key);
    }
    private void increment(String key,long now) {
        jdbc.update("INSERT INTO login_attempts(attempt_key,started_at,attempts) VALUES(?,?,1) ON CONFLICT(attempt_key) DO UPDATE SET attempts=attempts+1",key,now);
    }
}
