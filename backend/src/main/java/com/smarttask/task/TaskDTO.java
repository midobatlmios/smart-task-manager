package com.smarttask.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * TaskDTO — Objets de transfert pour l'API REST des tâches
 *
 * On sépare les DTOs des entités JPA pour :
 * - Ne jamais exposer les champs internes (user_id, etc.)
 * - Valider les données entrantes (@Valid)
 * - Avoir des shapes différents pour créer vs répondre
 */
public class TaskDTO {

    // ═══════════════════════════════════════
    // REQUEST — Corps de POST /api/tasks
    //           et    PUT  /api/tasks/{id}
    // ═══════════════════════════════════════
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 255, message = "Le titre ne peut pas dépasser 255 caractères")
        private String title;

        private String description;

        // Status par défaut : TODO (si non fourni)
        private TaskStatus status;

        // Priority par défaut : MEDIUM (si non fourni)
        private Priority priority;

        // Format attendu : "2025-06-15" (ISO 8601)
        private LocalDate dueDate;

        // Liste des noms de tags ex: ["pfe", "backend", "urgent"]
        private Set<String> tags;
    }

    // ═══════════════════════════════════════
    // RESPONSE — Ce que l'API retourne
    // ═══════════════════════════════════════
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {

        private Long id;
        private String title;
        private String description;
        private TaskStatus status;
        private Priority priority;
        private LocalDate dueDate;
        private Set<String> tags;

        // Champs IA (null jusqu'au Sprint 3)
        private Integer aiPriorityScore;
        private String aiSuggestion;
        private LocalDateTime aiAnalyzedAt;

        // Calculé dynamiquement (dueDate < today && status != DONE)
        private boolean overdue;

        // Horodatage
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    // ═══════════════════════════════════════
    // STATUS UPDATE — Corps de PATCH /api/tasks/{id}/status
    // ═══════════════════════════════════════
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusUpdate {
        private TaskStatus status;
    }
}
