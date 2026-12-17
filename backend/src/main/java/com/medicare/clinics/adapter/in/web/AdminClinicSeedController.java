package com.medicare.clinics.adapter.in.web;

import com.medicare.identity.application.model.SessionIdentity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/**
 * Local development fixture boundary. It is still authenticated and admin-only through the
 * /api/v1/admin/** security rule, and writes through the backend transaction rather than touching
 * the SQLite file from a client script.
 */
@RestController
@RequestMapping("/api/v1/admin/clinics")
public class AdminClinicSeedController {
    private final JdbcTemplate jdbc;

    public AdminClinicSeedController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record Request(String code, String name, String address, String phone, String timezone) {}
    public record View(long id, String code, String name, String address, String phone, String timezone, boolean active) {}

    @PostMapping
    @Transactional
    public View upsert(@AuthenticationPrincipal SessionIdentity actor, @RequestBody Request request) {
        if (request == null || blank(request.code()) || blank(request.name())) {
            throw new IllegalArgumentException("INVALID_INPUT");
        }
        String timezone = blank(request.timezone()) ? "Asia/Ho_Chi_Minh" : request.timezone().trim();
        jdbc.update("""
                insert into clinics(code,name,address,phone,timezone,is_active)
                values(?,?,?,?,?,1)
                on conflict(code) do update set name=excluded.name,address=excluded.address,
                    phone=excluded.phone,timezone=excluded.timezone,is_active=1
                """, request.code().trim(), request.name().trim(), request.address(), request.phone(), timezone);
        Long id = jdbc.queryForObject("select id from clinics where code=?", Long.class, request.code().trim());
        jdbc.update("insert into audit_logs(actor_user_id,action,entity_type,entity_key,summary,created_at) values(?,?,'clinic',?,'Development clinic fixture upserted',strftime('%s','now'))",
                actor.id(), "clinic.seeded", Long.toString(id));
        return jdbc.queryForObject("select id,code,name,address,phone,timezone,is_active from clinics where id=?",
                (rs, row) -> new View(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
                        rs.getString("address"), rs.getString("phone"), rs.getString("timezone"), rs.getBoolean("is_active")), id);
    }

    private static boolean blank(String value) { return value == null || value.trim().isEmpty(); }
}
