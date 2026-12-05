package com.medicare.foundation.adapter.out.persistence;

import com.medicare.foundation.application.port.out.DatabaseProbe;
import javax.sql.DataSource;
import java.sql.SQLException;

public final class SQLiteDatabaseProbe implements DatabaseProbe {
    private final DataSource source;

    public SQLiteDatabaseProbe(DataSource source) {
        this.source = source;
    }

    @Override
    public boolean isAvailable() {
        try (var db = source.getConnection(); var statement = db.createStatement()) {
            try (var rows = statement.executeQuery("PRAGMA foreign_keys")) {
                if (!rows.next() || rows.getInt(1) != 1) return false;
            }
            try (var rows = statement.executeQuery("SELECT 1")) {
                return rows.next() && rows.getInt(1) == 1;
            }
        } catch (SQLException failure) {
            return false;
        }
    }
}
