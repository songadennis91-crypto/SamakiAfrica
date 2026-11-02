package org.kenya.electoral;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot Application Entry Point for Kenya Electoral Integrity & Secure Voting Platform.
 * Used when running via Maven (`mvn spring-boot:run`) or in Eclipse / VS Code Spring Boot Dashboard.
 */
@SpringBootApplication
public class KenyaElectoralApplication {

    public static void main(String[] args) {
        System.out.println("Starting Kenya Electoral Integrity Platform via Spring Boot...");
        SpringApplication.run(KenyaElectoralApplication.class, args);
    }
}
