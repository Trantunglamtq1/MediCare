package com.medicare.foundation.infrastructure;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration(proxyBeanMethods = false)
public class DatabaseConfiguration {
    @Bean Path databasePath(@Value("${medicare.database-path}") String configured) throws IOException {
        Path path = Path.of(configured).toAbsolutePath().normalize();
        Files.createDirectories(path.getParent());
        return path;
    }

    @Bean(destroyMethod = "close")
    HikariDataSource dataSource(Path databasePath) {
        SQLiteConfig sqlite = new SQLiteConfig();
        sqlite.enforceForeignKeys(true);
        sqlite.enableRecursiveTriggers(true);
        sqlite.setBusyTimeout(5000);
        sqlite.setJournalMode(SQLiteConfig.JournalMode.DELETE);
        sqlite.setSynchronous(SQLiteConfig.SynchronousMode.FULL);
        SQLiteDataSource raw = new SQLiteDataSource(sqlite);
        raw.setUrl("jdbc:sqlite:" + databasePath);
        HikariConfig pool = new HikariConfig();
        pool.setDataSource(raw);
        pool.setMaximumPoolSize(1);
        pool.setMinimumIdle(0);
        pool.setConnectionTimeout(10000);
        pool.setPoolName("medicare-sqlite");
        return new HikariDataSource(pool);
    }

    @Bean FlywayMigrationStrategy migrationStrategy(DataSource source, Path databasePath) {
        return new VerifiedMigrationStrategy(source, databasePath);
    }
}
