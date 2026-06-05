package com.smarttask.task;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * TaskStatsDTO — Statistiques agrégées pour le Dashboard Analytics
 * Retourné par GET /api/analytics/summary
 *
 * Utilisé par Angular pour alimenter :
 * - Les 4 KPI cards (total, en cours, terminées, en retard)
 * - Le graphique donut (todo / inProgress / done)
 * - Le taux de complétion en %
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskStatsDTO {

    private long total;
    private long todo;
    private long inProgress;
    private long done;
    private long overdue;

    /** Pourcentage de tâches terminées : (done / total) * 100 */
    private int completionRate;
}
