package org.ikigaidigital;

import org.springframework.boot.SpringApplication;

/**
 * Starts the app against a throwaway PostgreSQL container with demo data,
 * so the only local prerequisites are a JDK and Docker: ./mvnw spring-boot:test-run
 */
public class LocalTimeDepositApplication {

    public static void main(String[] args) {
        SpringApplication.from(TimeDepositApplication::main)
                .with(PostgresContainerConfiguration.class)
                .withAdditionalProfiles("local")
                .run(args);
    }
}
