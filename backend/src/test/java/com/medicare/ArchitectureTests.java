package com.medicare;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.medicare.architecturefixture.application.ViolatingUseCase;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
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
                .allowEmptyShould(true).check(classes); // No domain rules until a business feature introduces one.
    }

    @Test void sameRuleRejectsDeliberateFrameworkDependency() {
        var invalid = new ClassFileImporter().importClasses(ViolatingUseCase.class);
        assertThat(INNER_BOUNDARY.evaluate(invalid).hasViolation()).isTrue();
        assertThat(INNER_BOUNDARY.evaluate(invalid).getFailureReport().toString())
                .contains("org.springframework.context.ApplicationContext");
    }
}
