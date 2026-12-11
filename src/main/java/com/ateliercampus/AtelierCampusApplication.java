package com.ateliercampus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Point d'entrée de la version Spring Boot de l'application AtelierCampus.
 */
@SpringBootApplication
@EntityScan("com.ateliercampus.entity")
@EnableJpaRepositories("com.ateliercampus.repository")
public class AtelierCampusApplication {

    public static void main(String[] args) {
        SpringApplication.run(AtelierCampusApplication.class, args);
    }
}
