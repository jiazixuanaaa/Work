package com.example.boss;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Application entry point for the recruiting market learning system.
 */
@EnableScheduling
@MapperScan("com.example.boss.mapper")
@SpringBootApplication
public class BossApplication {

    /**
     * Starts the Spring Boot application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(BossApplication.class, args);
    }

}
