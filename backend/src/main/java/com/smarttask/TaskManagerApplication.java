package com.smarttask;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Smart Task Manager — Point d'entrée principal
 *
 * PFE 2024-2025 : Système de Gestion Intelligente des Tâches avec IA
 * Stack : Spring Boot 3 · MySQL 8 · JWT · Anthropic Claude API · Angular 17
 *
 * Démarrage : mvn spring-boot:run  ou  java -jar target/smart-task-manager.jar
 * Swagger UI : http://localhost:8080/swagger-ui.html
 */
@SpringBootApplication
@EnableScheduling   // Active les @Scheduled jobs (analyse IA quotidienne Sprint 3)
public class TaskManagerApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskManagerApplication.class, args);
        System.out.println("""
                
                ╔══════════════════════════════════════════════════════╗
                ║        Smart Task Manager — Démarré avec succès      ║
                ║  API    : http://localhost:8080                       ║
                ║  Swagger: http://localhost:8080/swagger-ui.html       ║
                ║  Sprint : 1 — Authentification JWT                   ║
                ╚══════════════════════════════════════════════════════╝
                """);
    }
}
