package com.medicare;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.medicare.architecturefixture.application.ViolatingUseCase;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.*;

class ArchitectureTests {
    private static final ArchRule INNER_BOUNDARY = noClasses()
            .that().resideInAnyPackage("..application..", "..domain..")
            .should().dependOnClassesThat().resideOutsideOfPackages(
                    "java..", "com.medicare..application..", "com.medicare..domain..");

    @Test void productionApplicationExistsAndDependsOnlyInward() {
        var classes = new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.medicare");
        assertThat(classes.stream().filter(c -> c.getPackageName().contains(".application.")).count())
                .as("real application classes must exist").isGreaterThanOrEqualTo(2);
        INNER_BOUNDARY.check(classes);
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("..application..", "..adapter..", "..infrastructure..", "..bootstrap..")
                .check(classes);
        assertThat(classes.stream().filter(c -> c.getPackageName().contains("identity.application.usecase")).count())
                .as("all five identity use cases must be scanned").isEqualTo(5);
        assertThat(classes.stream().filter(c -> c.getPackageName().contains("identity.domain")).count()).isGreaterThanOrEqualTo(3);
        assertThat(classes.stream().filter(c -> c.getPackageName().contains("specialties.application.usecase")).count()).isEqualTo(4);
        assertThat(classes.stream().filter(c -> c.getPackageName().contains("specialties.domain")).count()).isGreaterThanOrEqualTo(3);
        assertThat(classes.stream().filter(c -> c.getPackageName().contains("doctors.application.usecase")).count()).isEqualTo(5);
        assertThat(classes.stream().filter(c -> c.getPackageName().contains("patients.application.usecase")).count()).isEqualTo(5);
        assertThat(classes.stream().filter(c -> c.getPackageName().contains("discovery.application.usecase")).count()).isEqualTo(4);
        assertThat(classes.stream().filter(c -> c.getPackageName().contains("deposits.application.usecase")).count()).isGreaterThanOrEqualTo(3);
        assertThat(classes.stream().filter(c -> c.getPackageName().contains("deposits.domain")).count()).isGreaterThanOrEqualTo(5);
        noClasses().that().resideOutsideOfPackage("..adapter.out.persistence..")
                .and().resideOutsideOfPackage("..bootstrap..")
                .should().dependOnClassesThat().resideInAnyPackage("..identity.adapter.out.persistence..","..specialties.adapter.out.persistence..","..doctors.adapter.out.persistence..","..patients.adapter.out.persistence..","..discovery.adapter.out.persistence..","..deposits.adapter.out.persistence..")
                .check(classes);
        slices().matching("com.medicare.(*)..")
                .should().beFreeOfCycles().check(classes);
    }

    @Test void sameRuleRejectsDeliberateFrameworkDependency() {
        var invalid = new ClassFileImporter().importClasses(ViolatingUseCase.class);
        assertThat(INNER_BOUNDARY.evaluate(invalid).hasViolation()).isTrue();
        assertThat(INNER_BOUNDARY.evaluate(invalid).getFailureReport().toString())
                .contains("org.springframework.context.ApplicationContext");
    }
}
