package com.medicare;

import com.medicare.foundation.adapter.out.persistence.EpochSecondsConverter;
import com.medicare.foundation.adapter.out.persistence.MedicareSQLiteDialect;
import com.medicare.foundation.infrastructure.MigrationTests;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;

class PersistenceMappingTests {
    @TempDir Path temp;

    private SessionFactory validate(Path path, Class<?> mapping) {
        var registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.connection.datasource", MigrationTests.source(path))
                .applySetting("hibernate.dialect", MedicareSQLiteDialect.class.getName())
                .applySetting("hibernate.hbm2ddl.auto", "validate")
                .applySetting("hibernate.hbm2ddl.jdbc_metadata_extraction_strategy", "individually")
                .build();
        try {
            return new MetadataSources(registry).addAnnotatedClass(mapping)
                    .addAnnotatedClass(EpochSecondsConverter.class).buildMetadata().buildSessionFactory();
        } catch (RuntimeException failure) {
            StandardServiceRegistryBuilder.destroy(registry);
            throw failure;
        }
    }

    @Test void validatesRealSchemaAndPreserves64BitIdsAndEpochSeconds() throws Exception {
        Path path = temp.resolve("mapping.sqlite");
        var source = MigrationTests.source(path);
        MigrationTests.flyway(source).migrate();
        long id = 4_000_000_001L;
        Instant created = Instant.ofEpochSecond(4_500_000_000L);
        try (var factory = validate(path, PatientMapping.class); var session = factory.openSession()) {
            var transaction = session.beginTransaction();
            var patient = new PatientMapping();
            patient.id = id; patient.code = "SYNTHETIC-64";
            patient.name = "Synthetic mapping fixture"; patient.createdAt = created;
            session.persist(patient);
            transaction.commit(); session.clear();
            var loaded = session.find(PatientMapping.class, id);
            assertThat(loaded.id).isEqualTo(id);
            assertThat(loaded.createdAt).isEqualTo(created);
        }
        try (var db = source.getConnection(); var st = db.createStatement();
             var rows = st.executeQuery("SELECT id,created_at FROM patients")) {
            assertThat(rows.next()).isTrue();
            assertThat(rows.getLong(1)).isEqualTo(id);
            assertThat(rows.getLong(2)).isEqualTo(created.getEpochSecond());
        }
    }

    @Test void wrongMappingFailsValidationWithoutCreatingMissingColumn() throws Exception {
        Path path = temp.resolve("invalid-mapping.sqlite");
        var source = MigrationTests.source(path);
        MigrationTests.flyway(source).migrate();
        assertThatThrownBy(() -> validate(path, InvalidMapping.class))
                .hasMessageContaining("missing column").hasMessageContaining("must_not_be_created");
        try (var db = source.getConnection(); var st = db.createStatement();
             var rows = st.executeQuery("SELECT COUNT(*) FROM pragma_table_info('patients') WHERE name='must_not_be_created'")) {
            assertThat(rows.next()).isTrue(); assertThat(rows.getLong(1)).isZero();
        }
    }

    @Test void epochConverterHandlesNullsAndSigned64BitSeconds() {
        var converter = new EpochSecondsConverter();
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
        for (long value : new long[]{-1L, 4_500_000_000L}) {
            assertThat(converter.convertToDatabaseColumn(converter.convertToEntityAttribute(value))).isEqualTo(value);
        }
    }

    @Entity(name = "FoundationPatientFixture") @Table(name = "patients")
    public static class PatientMapping {
        @Id Long id;
        @Column(name = "code") String code;
        @Column(name = "full_name") String name;
        @Column(name = "created_at") @Convert(converter = EpochSecondsConverter.class) Instant createdAt;
        public PatientMapping() {}
    }

    @Entity(name = "InvalidFoundationFixture") @Table(name = "patients")
    public static class InvalidMapping {
        @Id Long id;
        @Column(name = "must_not_be_created") String missing;
        public InvalidMapping() {}
    }
}
