package com.smarttask.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AnalyticsDTO — Données agrégées pour le Dashboard Angular
 *
 * Retourné par GET /api/analytics/summary
 *
 * Angular l'utilise pour alimenter :
 *   - Les 4 KPI cards (total, en cours, terminées, en retard)
 *   - Le graphique donut  (répartition par statut)
 *   - Le graphique barres (répartition par priorité)
 *   - Le graphique lignes (tendance hebdomadaire)
 *   - La liste des tâches en retard
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsDTO {

    // ── KPI Cards ─────────────────────────────────────────────

    /** Nombre total de tâches de l'utilisateur */
    private long totalTasks;

    /** Nombre de tâches à faire (TODO) */
    private long todoCount;

    /** Nombre de tâches en cours (IN_PROGRESS) */
    private long inProgressCount;

    /** Nombre de tâches terminées (DONE) */
    private long doneCount;

    /** Nombre de tâches en retard (dueDate dépassée + pas DONE) */
    private long overdueCount;

    /** Taux de complétion en % : (done / total) * 100 */
    private int completionRate;

    /** Score IA moyen sur les tâches analysées (1-10) */
    private double averageAiScore;

    // ── Graphique donut — répartition par statut ─────────────
    /** Données pour Chart.js donut : [todo, inProgress, done] */
    private List<Long> statusDistribution;

    // ── Graphique barres — répartition par priorité ──────────
    private long lowCount;
    private long mediumCount;
    private long highCount;
    private long urgentCount;

    // ── Graphique lignes — tendance hebdomadaire (4 semaines) ─

    /**
     * Tâches créées par semaine sur les 4 dernières semaines.
     * Ex: [3, 5, 2, 7]  (S1, S2, S3, S4)
     */
    private List<Long> weeklyCreated;

    /**
     * Tâches terminées par semaine sur les 4 dernières semaines.
     * Ex: [2, 4, 1, 5]
     */
    private List<Long> weeklyCompleted;

    /** Labels des 4 semaines : ["S1", "S2", "S3", "S4"] */
    private List<String> weeklyLabels;

    // ── Liste des tâches en retard ────────────────────────────
    private List<OverdueTaskItem> overdueTasks;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OverdueTaskItem {
        private Long   id;
        private String title;
        private String priority;
        private String dueDate;
        /** Nombre de jours de retard */
        private long   daysLate;
    }
}
