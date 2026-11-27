package org.ikigaidigital;

import org.springframework.boot.SpringApplication;

/**
 * Starts the app against a throwaway PostgreSQL container with demo data.
 *
 * <p>The only local prerequisites are a JDK and Docker: {@code ./mvnw spring-boot:test-run}.
 */
public class LocalTimeDepositApplication {

  /** Uses the local profile, which loads the demo data. */
  public static void main(String[] args) {
    SpringApplication.from(TimeDepositApplication::main)
        .with(PostgresContainerConfiguration.class)
        .withAdditionalProfiles("local")
        .run(args);
  }
}
