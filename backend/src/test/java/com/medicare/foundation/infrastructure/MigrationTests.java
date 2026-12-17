package com.medicare.foundation.infrastructure;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Connection;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.*;

public class MigrationTests {
    @TempDir Path temp;

    public static SQLiteDataSource source(Path path) {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.enableRecursiveTriggers(true);
        config.setBusyTimeout(5000);
        config.setJournalMode(SQLiteConfig.JournalMode.DELETE);
        config.setSynchronous(SQLiteConfig.SynchronousMode.FULL);
        SQLiteDataSource source = new SQLiteDataSource(config);
        source.setUrl("jdbc:sqlite:" + path.toAbsolutePath());
        return source;
    }

    public static Flyway flyway(DataSource source) {
        return Flyway.configure().dataSource(source).locations("classpath:db/migration")
                .sqlMigrationPrefix("").sqlMigrationSeparator("_").validateMigrationNaming(true)
                .baselineOnMigrate(false).cleanDisabled(true).load();
    }

    static byte[] resource(String name) throws Exception {
        try (var in = new ClassPathResource("db/migration/" + name).getInputStream()) { return in.readAllBytes(); }
    }

    public static void legacy(Path path, int version, boolean alternateLineEndings) throws Exception {
        SQLiteDataSource source = source(path);
        Flyway.configure().configuration(flyway(source).getConfiguration()).target(Integer.toString(version)).load().migrate();
        try (Connection db = source.getConnection(); var statement = db.createStatement()) {
            statement.execute("DROP TABLE flyway_schema_history");
            statement.execute("CREATE TABLE schema_migrations(version INTEGER PRIMARY KEY,filename TEXT NOT NULL UNIQUE,checksum TEXT NOT NULL,applied_at INTEGER NOT NULL DEFAULT(CAST(strftime('%s','now') AS INTEGER))) STRICT");
            String[] names = {"001_initial.sql", "002_history_guards.sql", "003_login_attempts.sql","004_doctor_booking_guard.sql","005_patient_booking_guard.sql"};
            for (int i=0;i<version;i++) {
                byte[] bytes = resource(names[i]);
                if (alternateLineEndings) {
                    String lf = new String(bytes, StandardCharsets.UTF_8).replace("\r\n", "\n");
                    bytes = (new String(bytes, StandardCharsets.UTF_8).contains("\r\n") ? lf : lf.replace("\n", "\r\n")).getBytes(StandardCharsets.UTF_8);
                }
                try (var insert = db.prepareStatement("INSERT INTO schema_migrations(version,filename,checksum) VALUES(?,?,?)")) {
                    insert.setInt(1,i+1); insert.setString(2,names[i]);
                    insert.setString(3,HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))); insert.executeUpdate();
                }
            }
            statement.execute("PRAGMA user_version="+version);
        }
    }

    static long scalar(DataSource source, String sql) throws Exception {
        try (var db=source.getConnection();var statement=db.createStatement();var rows=statement.executeQuery(sql)) { rows.next(); return rows.getLong(1); }
    }

    @Test void freshDatabaseAndRepeatedStartup() throws Exception {
        Path path=temp.resolve("fresh.sqlite"); var ds=source(path); var engine=flyway(ds);
        new VerifiedMigrationStrategy(ds,path).migrate(engine);
        assertThat(scalar(ds,"PRAGMA user_version")).isEqualTo(13);
        assertThat(scalar(ds,"SELECT COUNT(*) FROM flyway_schema_history WHERE success=1")).isEqualTo(13);
        new VerifiedMigrationStrategy(ds,path).migrate(engine);
        assertThat(scalar(ds,"SELECT COUNT(*) FROM flyway_schema_history WHERE success=1")).isEqualTo(13);
        assertThat(scalar(ds,"PRAGMA foreign_keys")).isEqualTo(1);
        assertThat(scalar(ds,"PRAGMA recursive_triggers")).isEqualTo(1);
    }

    @Test void adoptsV1AndV2PreservingDataWithBackup() throws Exception {
        for (int version : new int[]{1,2,3,4,5}) {
            Path path=temp.resolve("v"+version+".sqlite"); legacy(path,version,false); var ds=source(path);
            try(var db=ds.getConnection();var st=db.createStatement()) {
                st.execute("INSERT INTO patients(code,full_name) VALUES('SYNTHETIC','Patient sample')");
            }
            new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds));
            assertThat(scalar(ds,"SELECT COUNT(*) FROM patients WHERE code='SYNTHETIC'")).isEqualTo(1);
            assertThat(scalar(ds,"PRAGMA user_version")).isEqualTo(13);
            assertThat(scalar(ds,"SELECT COUNT(*) FROM schema_migrations")).isEqualTo(version);
            try(var backups=Files.list(temp.resolve("backups"))) {
                Path backup=backups.filter(p->p.getFileName().toString().startsWith(path.getFileName().toString()+".")).findFirst().orElseThrow();
                assertThat(scalar(source(backup),"SELECT COUNT(*) FROM patients")).isEqualTo(1);
                assertThat(scalar(source(backup),"SELECT COUNT(*) FROM sqlite_schema WHERE name='flyway_schema_history'")).isZero();
            }
            new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds));
        }
    }

    @Test void supportsOnlyKnownLineEndingHashVariants() throws Exception {
        Path path=temp.resolve("line-endings.sqlite"); legacy(path,2,true); var ds=source(path);
        new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds));
        assertThat(scalar(ds,"PRAGMA user_version")).isEqualTo(13);
    }

    @Test void rejectsModifiedChecksumBeforeHistoryWrite() throws Exception {
        Path path=temp.resolve("tamper.sqlite"); legacy(path,2,false); var ds=source(path);
        try(var db=ds.getConnection();var st=db.createStatement()) { st.execute("UPDATE schema_migrations SET checksum='bad' WHERE version=1"); }
        assertThatThrownBy(()->new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds))).hasMessageContaining("checksum");
        assertThat(scalar(ds,"SELECT COUNT(*) FROM sqlite_schema WHERE name='flyway_schema_history'")).isZero();
    }

    @Test void rejectsSchemaDriftAndUnknownDatabase() throws Exception {
        Path path=temp.resolve("drift.sqlite"); legacy(path,2,false); var ds=source(path);
        try(var db=ds.getConnection();var st=db.createStatement()) { st.execute("DROP TRIGGER invoice_state"); }
        assertThatThrownBy(()->new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds))).hasMessageContaining("schema");
        assertThat(scalar(ds,"SELECT COUNT(*) FROM sqlite_schema WHERE name='flyway_schema_history'")).isZero();
        Path other=temp.resolve("unknown.sqlite"); var unknown=source(other);
        try(var db=unknown.getConnection();var st=db.createStatement()) { st.execute("CREATE TABLE unrelated(id INTEGER)"); }
        assertThatThrownBy(()->new VerifiedMigrationStrategy(unknown,other).migrate(flyway(unknown))).hasMessageContaining("Unrecognized");
    }

    @Test void rejectsUnknownLegacyVersionAndInvalidForeignKey() throws Exception {
        Path path=temp.resolve("version.sqlite"); legacy(path,2,false); var ds=source(path);
        try(var db=ds.getConnection();var st=db.createStatement()) { st.execute("PRAGMA user_version=99"); }
        assertThatThrownBy(()->new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds))).hasMessageContaining("version");
        Path invalid=temp.resolve("orphan.sqlite"); legacy(invalid,2,false); var orphan=source(invalid);
        try(var db=orphan.getConnection();var st=db.createStatement()) {
            st.execute("PRAGMA foreign_keys=OFF"); st.execute("INSERT INTO user_roles(user_id,role_id) VALUES(999,1)");
        }
        assertThatThrownBy(()->new VerifiedMigrationStrategy(orphan,invalid).migrate(flyway(orphan))).hasMessageContaining("integrity");
    }

    @Test void failedPendingMigrationRollsBackItsWrites() throws Exception {
        Path path=temp.resolve("rollback.sqlite");var ds=source(path);
        new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds));
        Path migrations=Files.createDirectory(temp.resolve("bad-migrations"));
        for(String name : new String[]{"001_initial.sql","002_history_guards.sql","003_login_attempts.sql","004_doctor_booking_guard.sql","005_patient_booking_guard.sql","006_patient_booking.sql"}) Files.write(migrations.resolve(name),resource(name));
        Files.writeString(migrations.resolve("007_invalid.sql"),"CREATE TABLE partial_change(id INTEGER);\nINVALID SQL;\n");
        Flyway bad=Flyway.configure().configuration(flyway(ds).getConfiguration()).locations("filesystem:"+migrations).load();
        assertThatThrownBy(bad::migrate).isInstanceOf(RuntimeException.class);
        assertThat(scalar(ds,"SELECT COUNT(*) FROM sqlite_schema WHERE name='partial_change'")).isZero();
        new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds));
        assertThat(scalar(ds,"PRAGMA user_version")).isEqualTo(13);
    }

    @Test void detectsOwnedSchemaDriftOnRestart() throws Exception {
        Path path=temp.resolve("owned-drift.sqlite");var ds=source(path);
        new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds));
        try(var db=ds.getConnection();var st=db.createStatement()) { st.execute("DROP TRIGGER invoice_state"); }
        assertThatThrownBy(()->new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds))).hasMessageContaining("schema");
    }

    @Test void preservesWhitespaceInsideSqlLiteralsWhenCheckingSchema() throws Exception {
        Path path=temp.resolve("literal-drift.sqlite");legacy(path,2,false);var ds=source(path);
        String sql;
        try(var db=ds.getConnection();var st=db.createStatement();var rows=st.executeQuery("SELECT sql FROM sqlite_schema WHERE name='invoice_state'")) {
            assertThat(rows.next()).isTrue();sql=rows.getString(1);
        }
        // Change only a quoted trigger error message, retaining the trigger name/identifiers.
        var match=java.util.regex.Pattern.compile("'([^']* [^']*)'").matcher(sql);
        assertThat(match.find()).isTrue();
        String changed=sql.substring(0,match.start(1))+match.group(1).replaceFirst(" ","  ")+sql.substring(match.end(1));
        try(var db=ds.getConnection();var st=db.createStatement()) { st.execute("DROP TRIGGER invoice_state");st.execute(changed); }
        assertThatThrownBy(()->new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds))).hasMessageContaining("schema");
        assertThat(scalar(ds,"SELECT COUNT(*) FROM sqlite_schema WHERE name='flyway_schema_history'")).isZero();
    }

    @Test void refusesAdoptionWhenBackupCannotBeCreated() throws Exception {
        Path folder=Files.createDirectory(temp.resolve("backup-failure"));
        Path path=folder.resolve("legacy.sqlite");legacy(path,2,false);var ds=source(path);
        Files.writeString(folder.resolve("backups"),"block backup directory creation");
        assertThatThrownBy(()->new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds))).isInstanceOf(IllegalStateException.class);
        assertThat(scalar(ds,"SELECT COUNT(*) FROM sqlite_schema WHERE name='flyway_schema_history'")).isZero();
    }

    @Test void refusesConcurrentMigrationLock() throws Exception {
        Path path=temp.resolve("locked.sqlite");var ds=source(path);
        Path lockPath=path.resolveSibling(path.getFileName()+".migration.lock");
        try(var channel=java.nio.channels.FileChannel.open(lockPath,java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.WRITE);
            var lock=channel.lock()) {
            assertThat(lock.isValid()).isTrue();
            assertThatThrownBy(()->new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds))).isInstanceOf(IllegalStateException.class);
        }
        assertThat(Files.exists(path)).isFalse();
    }

    @Test void refusesWrongLegacyFilenameAndUnknownHistoryVersion() throws Exception {
        for(boolean wrongName:new boolean[]{true,false}) {
            Path path=temp.resolve("history-"+wrongName+".sqlite");legacy(path,2,false);var ds=source(path);
            try(var db=ds.getConnection();var st=db.createStatement()) {
                st.execute(wrongName?"UPDATE schema_migrations SET filename='001_other.sql' WHERE version=1"
                        :"INSERT INTO schema_migrations(version,filename,checksum) VALUES(3,'003_unknown.sql','bad')");
            }
            assertThatThrownBy(()->new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds))).isInstanceOf(IllegalStateException.class);
            assertThat(scalar(ds,"SELECT COUNT(*) FROM sqlite_schema WHERE name='flyway_schema_history'")).isZero();
        }
    }

    @Test void ownedDatabaseAppliesValidPendingMigrationAndRestarts() throws Exception {
        Path path=temp.resolve("pending.sqlite");var ds=source(path);
        new VerifiedMigrationStrategy(ds,path).migrate(flyway(ds));
        Path scripts=Files.createDirectory(temp.resolve("next-migrations"));
        for(String name:new String[]{"001_initial.sql","002_history_guards.sql","003_login_attempts.sql","004_doctor_booking_guard.sql","005_patient_booking_guard.sql","006_patient_booking.sql","007_medical_records.sql","008_prescription_lifecycle.sql","009_follow_up_orders.sql","010_notification_foundation.sql","011_appointment_reminders.sql","012_health_metrics.sql","013_appointment_deposits.sql"}) Files.write(scripts.resolve(name),resource(name));
        Files.writeString(scripts.resolve("014_fixture.sql"),"CREATE TABLE foundation_fixture(id INTEGER PRIMARY KEY) STRICT;\n");
        Flyway next=Flyway.configure().configuration(flyway(ds).getConfiguration()).locations("filesystem:"+scripts).load();
        new VerifiedMigrationStrategy(ds,path).migrate(next);
        assertThat(scalar(ds,"PRAGMA user_version")).isEqualTo(14);
        new VerifiedMigrationStrategy(ds,path).migrate(next);
        assertThat(scalar(ds,"SELECT COUNT(*) FROM flyway_schema_history WHERE success=1")).isEqualTo(14);
    }
}
