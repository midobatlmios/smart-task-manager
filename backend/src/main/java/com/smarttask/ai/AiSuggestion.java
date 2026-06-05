package com.smarttask.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AiSuggestion — DTOs pour la communication avec Claude et le retour à Angular
 *
 * Flux :
 *   TaskService → AiService → Claude API → AiSuggestion.AnalysisResponse → Angular
 */
public class AiSuggestion {

    // ─────────────────────────────────────────────────────────
    // Suggestion pour UNE tâche (retournée par Claude)
    // ─────────────────────────────────────────────────────────
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TaskSuggestion {

        /** ID de la tâche analysée */
        private Long taskId;

        /**
         * Score de priorité IA : 1 (faible urgence) → 10 (critique)
         * Calculé par Claude en fonction du titre, de la date,
         * de la priorité actuelle et du statut.
         */
        private Integer score;

        /** Explication textuelle de Claude (en français, 1-2 phrases) */
        private String suggestion;

        /**
         * Position recommandée dans le planning du jour.
         * 1 = à traiter en premier aujourd'hui.
         */
        private Integer recommendedOrder;
    }

    // ─────────────────────────────────────────────────────────
    // Réponse complète renvoyée à Angular
    // ─────────────────────────────────────────────────────────
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnalysisResponse {

        /** Liste des suggestions, une par tâche analysée */
        private List<TaskSuggestion> suggestions;

        /**
         * Planning journalier narratif généré par Claude.
         * Ex: "Commencez par la tâche 3 car elle est en retard.
         *      Ensuite traitez la tâche 1 avant 18h..."
         */
        private String dailyPlan;

        /** Nombre de tâches analysées dans cette session */
        private int analyzedCount;
    }
}
