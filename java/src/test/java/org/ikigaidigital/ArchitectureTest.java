package org.ikigaidigital;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Enforces the hexagonal dependency direction: adapters -> application -> domain.
 * The domain lives in the root package (TimeDeposit and TimeDepositCalculator are
 * shared classes that must not move) plus the interest package.
 */
class ArchitectureTest {

    private static final JavaClasses PRODUCTION_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("org.ikigaidigital");

    @Test
    void domainDependsOnNothingButTheJdk() {
        noClasses()
                .that().resideInAnyPackage("org.ikigaidigital", "org.ikigaidigital.interest")
                .and().doNotHaveSimpleName("TimeDepositApplication")
                .should().dependOnClassesThat()
                .resideOutsideOfPackages("java..", "org.ikigaidigital", "org.ikigaidigital.interest")
                .check(PRODUCTION_CLASSES);
    }

    @Test
    void applicationDoesNotDependOnAdapters() {
        noClasses()
                .that().resideInAPackage("org.ikigaidigital.application..")
                .should().dependOnClassesThat().resideInAPackage("org.ikigaidigital.adapter..")
                .check(PRODUCTION_CLASSES);
    }
}
