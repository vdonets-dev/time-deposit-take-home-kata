package org.ikigaidigital;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Enforces the hexagonal dependency direction: adapters -> application -> domain. */
class ArchitectureTest {

  private static final DescribedPredicate<JavaClass> DOMAIN =
      resideInAPackage("org.ikigaidigital.domain..")
          .or(equivalentTo(TimeDeposit.class))
          .or(equivalentTo(TimeDepositCalculator.class));
  private static final String APPLICATION = "org.ikigaidigital.application..";
  private static final String ADAPTERS = "org.ikigaidigital.adapter..";

  private static final JavaClasses PRODUCTION_CLASSES =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages("org.ikigaidigital");

  @ParameterizedTest(name = "{0}")
  @MethodSource("rules")
  void productionCode_followsArchitectureRule(ArchRule rule) {
    rule.check(PRODUCTION_CLASSES);
  }

  static Stream<Named<ArchRule>> rules() {
    return Stream.of(
        Named.of(
            "the domain depends only on the JDK",
            noClasses()
                .that(DOMAIN)
                .should()
                .dependOnClassesThat(
                    DescribedPredicate.not(DOMAIN.or(resideInAPackage("java.."))))),
        Named.of(
            "the application layer does not depend on adapters or infrastructure",
            noClasses()
                .that()
                .resideInAPackage(APPLICATION)
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                    ADAPTERS,
                    "org.ikigaidigital.config..",
                    "org.springframework.jdbc..",
                    "org.springframework.web..",
                    "java.sql..",
                    "javax.sql..")));
  }
}
