package org.ikigaidigital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Spring Boot entry point; it sits in the root package so component scanning covers every layer.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class TimeDepositApplication {

  /** Starts the application. */
  public static void main(String[] args) {
    SpringApplication.run(TimeDepositApplication.class, args);
  }
}
