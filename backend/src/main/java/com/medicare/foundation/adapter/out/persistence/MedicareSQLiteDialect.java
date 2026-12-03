package com.medicare.foundation.adapter.out.persistence;

import java.sql.Types;
import org.hibernate.community.dialect.SQLiteDialect;

/** SQLite INTEGER stores signed64-bit values. Keep JDBC Long extraction, including after2038. */
public class MedicareSQLiteDialect extends SQLiteDialect {
    public MedicareSQLiteDialect() { super(org.hibernate.dialect.DatabaseVersion.make(3,37)); }
    @Override public boolean equivalentTypes(int expected,int actual) {
        return super.equivalentTypes(expected,actual)
                || (expected==Types.BIGINT && actual==Types.INTEGER)
                || (expected==Types.INTEGER && actual==Types.BIGINT);
    }
}
