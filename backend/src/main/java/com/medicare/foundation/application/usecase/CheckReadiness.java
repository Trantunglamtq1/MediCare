package com.medicare.foundation.application.usecase;

import com.medicare.foundation.application.port.out.DatabaseProbe;
import java.util.Objects;

public final class CheckReadiness {
    private final DatabaseProbe database;

    public CheckReadiness(DatabaseProbe database) {
        this.database = Objects.requireNonNull(database);
    }

    public boolean isReady() {
        return database.isAvailable();
    }
}
