package com.ateliercampus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@SpringBootApplication
@EntityScan("com.ateliercampus.model")
@EnableJpaRepositories("com.ateliercampus.repository")
@EnableMethodSecurity
public class AtelierCampusApplication {
    public static void main(String[] args) {
        SpringApplication.run(AtelierCampusApplication.class, args);
    }
}
