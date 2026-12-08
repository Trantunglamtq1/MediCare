package com.medicare.medications.adapter.in.web;

import com.medicare.identity.application.model.SessionIdentity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** Local development fixture boundary; protected by the admin role rule. */
@RestController
@RequestMapping("/api/v1/admin/medications")
public class AdminMedicationSeedController {
    private final JdbcTemplate jdbc;

    public AdminMedicationSeedController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record Request(String code, String name, String activeIngredient, String strength, String dosageForm, String stockUnit) {}
    public record View(long id, String code, String name, String activeIngredient, String strength, String dosageForm, String stockUnit, boolean active) {}

    @PostMapping
    @Transactional
    public View upsert(@AuthenticationPrincipal SessionIdentity actor, @RequestBody Request request) {
        if (request == null || blank(request.code()) || blank(request.name()) || blank(request.stockUnit())) {
            throw new IllegalArgumentException("INVALID_INPUT");
        }
        jdbc.update("""
                insert into medications(code,name,active_ingredient,strength,dosage_form,stock_unit,is_active)
                values(?,?,?,?,?,?,1)
                on conflict(code) do update set name=excluded.name,active_ingredient=excluded.active_ingredient,
                    strength=excluded.strength,dosage_form=excluded.dosage_form,stock_unit=excluded.stock_unit,is_active=1
                """, request.code().trim(), request.name().trim(), request.activeIngredient(), request.strength(),
                request.dosageForm(), request.stockUnit().trim());
        Long id = jdbc.queryForObject("select id from medications where code=?", Long.class, request.code().trim());
        jdbc.update("insert into audit_logs(actor_user_id,action,entity_type,entity_key,summary,created_at) values(?,?,'medication',?,'Development medication fixture upserted',strftime('%s','now'))",
                actor.id(), "medication.seeded", Long.toString(id));
        return jdbc.queryForObject("select id,code,name,active_ingredient,strength,dosage_form,stock_unit,is_active from medications where id=?",
                (rs, row) -> new View(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
                        rs.getString("active_ingredient"), rs.getString("strength"), rs.getString("dosage_form"),
                        rs.getString("stock_unit"), rs.getBoolean("is_active")), id);
    }

    private static boolean blank(String value) { return value == null || value.trim().isEmpty(); }
}
