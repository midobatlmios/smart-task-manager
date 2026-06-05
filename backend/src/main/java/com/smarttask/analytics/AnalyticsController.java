package com.smarttask.analytics;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * AnalyticsController — Endpoint du Dashboard Analytics
 *
 * ┌──────────────────────────────────────────────────────────────┐
 * │  GET /api/analytics/summary  → Toutes les stats du Dashboard │
 * └──────────────────────────────────────────────────────────────┘
 *
 * Protégé par JWT.
 * Retourne toutes les données dont Angular a besoin
 * pour alimenter les graphiques Chart.js en un seul appel.
 */
@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Slf4j
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    /**
     * GET /api/analytics/summary
     *
     * Retourne toutes les statistiques agrégées de l'utilisateur connecté.
     *
     * Réponse (200 OK) :
     * {
     *   "totalTasks": 12,
     *   "todoCount": 4,
     *   "inProgressCount": 3,
     *   "doneCount": 5,
     *   "overdueCount": 2,
     *   "completionRate": 42,
     *   "averageAiScore": 6.8,
     *
     *   "statusDistribution": [4, 3, 5],
     *
     *   "lowCount": 2,
     *   "mediumCount": 4,
     *   "highCount": 4,
     *   "urgentCount": 2,
     *
     *   "weeklyCreated":   [3, 5, 2, 7],
     *   "weeklyCompleted": [2, 4, 1, 5],
     *   "weeklyLabels":    ["S1", "S2", "S3", "S4"],
     *
     *   "overdueTasks": [
     *     { "id": 1, "title": "Rapport PFE", "priority": "HIGH",
     *       "dueDate": "15/05/2025", "daysLate": 3 }
     *   ]
     * }
     */
    @GetMapping("/summary")
    public ResponseEntity<AnalyticsDTO> getSummary() {
        log.debug("Dashboard analytics demandé");
        return ResponseEntity.ok(analyticsService.getSummary());
    }
}
