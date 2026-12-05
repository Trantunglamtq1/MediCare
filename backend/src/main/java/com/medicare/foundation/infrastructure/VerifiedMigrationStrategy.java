package com.medicare.foundation.infrastructure;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.core.io.ClassPathResource;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import javax.sql.DataSource;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.sql.Connection;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Explicit, fail-closed legacy adoption. No blanket baseline-on-migrate or reset. */
public final class VerifiedMigrationStrategy implements FlywayMigrationStrategy {
    private final DataSource source;
    private final Path path;
    private static final String[] LEGACY={"001_initial.sql","002_history_guards.sql","003_login_attempts.sql","004_doctor_booking_guard.sql","005_patient_booking_guard.sql"};
    public VerifiedMigrationStrategy(DataSource source,Path path) { this.source=source;this.path=path.toAbsolutePath(); }

    @Override public void migrate(Flyway flyway) {
        try {
            Files.createDirectories(path.getParent());
            Path lockPath=path.resolveSibling(path.getFileName()+".migration.lock");
            try(var channel=FileChannel.open(lockPath,StandardOpenOption.CREATE,StandardOpenOption.WRITE);
                var lock=channel.tryLock()) {
                if(lock==null) throw new IllegalStateException("Another migration process owns this database");
                boolean owned;
                boolean legacy;
                int version=0;
                Map<String,String> schema=null;
                try(var db=source.getConnection()) {
                    integrity(db);
                    owned=exists(db,"flyway_schema_history");legacy=exists(db,"schema_migrations");
                    if(legacy) version=verifyHistory(db,!owned);
                    if(!owned && !legacy && !schema(db).isEmpty()) throw new IllegalStateException("Unrecognized nonempty database; adoption refused");
                    schema=schema(db);
                    if(owned) try(var query=db.createStatement();var rows=query.executeQuery("SELECT COUNT(*) FROM flyway_schema_history WHERE success=0")) {
                        if(rows.next() && rows.getLong(1)>0) throw new IllegalStateException("Failed migration history requires operator investigation");
                    }
                }
                // All main-pool connections are closed before Flyway/reference work.
                if(owned) {
                    var current=flyway.info().current();
                    if(current==null) {
                        if(!schema.isEmpty()) throw new IllegalStateException("Unrecognized schema with empty Flyway history");
                    } else {
                        compareReference(flyway,Integer.parseInt(current.getVersion().toString()),schema);
                    }
                } else if(legacy) {
                    compareReference(flyway,version,schema);
                    backup();
                    Flyway.configure().configuration(flyway.getConfiguration()).baselineVersion(Integer.toString(version)).load().baseline();
                }
                flyway.migrate();
                String current=flyway.info().current().getVersion().toString();
                if(!current.matches("[0-9]+")) throw new IllegalStateException("Unsupported migration version format");
                Map<String,String> migratedSchema;
                try(var db=source.getConnection()) { integrity(db);migratedSchema=schema(db); }
                compareReference(flyway,Integer.parseInt(current),migratedSchema);
                try(var db=source.getConnection();var statement=db.createStatement()) { statement.execute("PRAGMA user_version="+current); }
            }
        } catch(Exception ex) {
            if(ex instanceof IllegalStateException failure) throw failure;
            throw new IllegalStateException("Verified database migration failed: "+ex.getMessage(),ex);
        }
    }

    private int verifyHistory(Connection db,boolean checkVersion) throws Exception {
        int count=0;
        try(var statement=db.createStatement();var rows=statement.executeQuery("SELECT version,filename,checksum FROM schema_migrations ORDER BY version")) {
            while(rows.next()) {
                int version=rows.getInt(1);
                if(version!=count+1 || version>LEGACY.length) throw new IllegalStateException("Unknown legacy migration version");
                if(!LEGACY[count].equals(rows.getString(2))) throw new IllegalStateException("Legacy filename/checksum mismatch");
                byte[] bytes;
                try(var in=new ClassPathResource("db/migration/"+LEGACY[count]).getInputStream()) { bytes=in.readAllBytes(); }
                String lf=new String(bytes,StandardCharsets.UTF_8).replace("\r\n","\n");
                String recorded=rows.getString(3);
                if(!digest(bytes).equals(recorded) && !digest(lf.getBytes(StandardCharsets.UTF_8)).equals(recorded)
                        && !digest(lf.replace("\n","\r\n").getBytes(StandardCharsets.UTF_8)).equals(recorded)) throw new IllegalStateException("Legacy migration checksum mismatch");
                count++;
            }
        }
        if(count<1) throw new IllegalStateException("Missing legacy migration version");
        if(checkVersion) try(var statement=db.createStatement();var rows=statement.executeQuery("PRAGMA user_version")) {
            if(!rows.next()||rows.getInt(1)!=count) throw new IllegalStateException("Legacy user_version mismatch");
        }
        return count;
    }

    private void compareReference(Flyway original,int version,Map<String,String> actual) throws Exception {
        Path reference=Files.createTempFile(path.getParent(),"schema-reference-",".sqlite");
        try {
            var raw=rawSource(reference);
            Flyway.configure().configuration(original.getConfiguration()).dataSource(raw).target(Integer.toString(version)).load().migrate();
            try(var db=raw.getConnection()) {
                if(!schema(db).equals(actual)) throw new IllegalStateException("Database schema differs from recognized migration schema");
            }
        } finally { Files.deleteIfExists(reference); }
    }

    private void backup() throws Exception {
        Path folder=path.resolveSibling("backups");Files.createDirectories(folder);
        Path backup=folder.resolve(path.getFileName()+"."+System.currentTimeMillis()+"."+UUID.randomUUID()+".sqlite");
        try(var db=source.getConnection();var statement=db.prepareStatement("VACUUM INTO ?")) {
            if(!db.getAutoCommit()) throw new IllegalStateException("Backup requires no open transaction");
            statement.setString(1,backup.toString());statement.execute();
        }
        try(var db=rawSource(backup).getConnection()) { integrity(db); }
    }

    private static SQLiteDataSource rawSource(Path path) {
        SQLiteConfig config=new SQLiteConfig();config.enforceForeignKeys(true);config.enableRecursiveTriggers(true);
        config.setBusyTimeout(5000);config.setJournalMode(SQLiteConfig.JournalMode.DELETE);
        SQLiteDataSource source=new SQLiteDataSource(config);source.setUrl("jdbc:sqlite:"+path);return source;
    }
    private static boolean exists(Connection db,String table) throws Exception {
        try(var statement=db.prepareStatement("SELECT 1 FROM sqlite_schema WHERE type='table' AND name=?")) {
            statement.setString(1,table);try(var rows=statement.executeQuery()) { return rows.next(); }
        }
    }
    private static Map<String,String> schema(Connection db) throws Exception {
        Map<String,String> result=new TreeMap<>();
        try(var statement=db.createStatement();var rows=statement.executeQuery("SELECT type,name,sql FROM sqlite_schema WHERE sql IS NOT NULL AND name NOT LIKE 'sqlite_%' AND tbl_name NOT IN ('schema_migrations','flyway_schema_history') ORDER BY type,name")) {
            while(rows.next()) result.put(rows.getString(1)+":"+rows.getString(2),normalizeSql(rows.getString(3)));
        }
        return result;
    }

    /** Normalize formatting outside SQL quotes only; literal whitespace has meaning. */
    private static String normalizeSql(String sql) {
        StringBuilder result=new StringBuilder();
        char quote=0;
        boolean whitespace=false;
        for(int i=0;i<sql.length();i++) {
            char c=sql.charAt(i);
            char next=i+1<sql.length()?sql.charAt(i+1):0;
            if(quote!=0) {
                result.append(c);
                if(c==quote) {
                    if(next==quote && quote!=']') { result.append(next);i++; }
                    else quote=0;
                }
                continue;
            }
            if(c=='-' && next=='-') {
                while(i<sql.length() && sql.charAt(i)!='\n') i++;
                whitespace=true;continue;
            }
            if(c=='/' && next=='*') {
                i+=2;
                while(i+1<sql.length() && !(sql.charAt(i)=='*' && sql.charAt(i+1)=='/')) i++;
                i++;whitespace=true;continue;
            }
            if(Character.isWhitespace(c)) { whitespace=true;continue; }
            if(whitespace && !result.isEmpty()) result.append(' ');
            whitespace=false;
            result.append(c);
            if(c=='\'' || c=='"' || c=='`') quote=c;
            else if(c=='[') quote=']';
        }
        return result.toString();
    }
    private static void integrity(Connection db) throws Exception {
        try(var statement=db.createStatement();var rows=statement.executeQuery("PRAGMA integrity_check")) {
            if(!rows.next()||!"ok".equals(rows.getString(1))||rows.next()) throw new IllegalStateException("Database integrity check failed");
        }
        try(var statement=db.createStatement();var rows=statement.executeQuery("PRAGMA foreign_key_check")) {
            if(rows.next()) throw new IllegalStateException("Database foreign key integrity check failed");
        }
    }
    private static String digest(byte[] value) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value)); }
}
