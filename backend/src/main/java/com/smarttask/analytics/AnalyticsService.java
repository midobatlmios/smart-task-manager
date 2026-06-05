package com.smarttask.analytics;

import com.smarttask.task.*;
import com.smarttask.user.User;
import com.smarttask.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * AnalyticsService — Calcul des données du Dashboard
 *
 * Toutes les requêtes sont scopées à l'utilisateur connecté.
 * Toutes les méthodes sont readOnly pour optimiser les performances.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    private final TaskRepository  taskRepository;
    private final UserRepository  userRepository;

    private static final DateTimeFormatter DATE_FMT =
        DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Calcule toutes les statistiques du Dashboard en un seul appel.
     * Angular reçoit tout ce dont il a besoin en une requête HTTP.
     */
    @Transactional(readOnly = true)
    public AnalyticsDTO getSummary() {
        User currentUser = getCurrentUser();

        // ── Comptages de base ─────────────────────────────────
        long total      = taskRepository.countByUser(currentUser);
        long todo       = taskRepository.countByUserAndStatus(currentUser, TaskStatus.TODO);
        long inProgress = taskRepository.countByUserAndStatus(currentUser, TaskStatus.IN_PROGRESS);
        long done       = taskRepository.countByUserAndStatus(currentUser, TaskStatus.DONE);

        // ── Tâches en retard ──────────────────────────────────
        List<Task> overdueTasks = taskRepository
            .findOverdueTasks(currentUser, LocalDate.now());
        long overdueCount = overdueTasks.size();

        // ── Taux de complétion ────────────────────────────────
        int completionRate = total > 0 ? (int) ((done * 100) / total) : 0;

        // ── Score IA moyen ────────────────────────────────────
        double avgAiScore = taskRepository
            .findByUserOrderByCreatedAtDesc(currentUser)
            .stream()
            .filter(t -> t.getAiPriorityScore() != null)
            .mapToInt(Task::getAiPriorityScore)
            .average()
            .orElse(0.0);

        // ── Répartition par priorité ──────────────────────────
        long lowCount    = countByPriority(currentUser, Priority.LOW);
        long mediumCount = countByPriority(currentUser, Priority.MEDIUM);
        long highCount   = countByPriority(currentUser, Priority.HIGH);
        long urgentCount = countByPriority(currentUser, Priority.URGENT);

        // ── Tendance hebdomadaire (4 semaines glissantes) ─────
        WeeklyTrend trend = buildWeeklyTrend(currentUser);

        // ── Liste des tâches en retard (pour le tableau) ──────
        List<AnalyticsDTO.OverdueTaskItem> overdueItems =
            buildOverdueItems(overdueTasks);

        return AnalyticsDTO.builder()
            // KPIs
            .totalTasks(total)
            .todoCount(todo)
            .inProgressCount(inProgress)
            .doneCount(done)
            .overdueCount(overdueCount)
            .completionRate(completionRate)
            .averageAiScore(Math.round(avgAiScore * 10.0) / 10.0)
            // Donut
            .statusDistribution(List.of(todo, inProgress, done))
            // Barres priorité
            .lowCount(lowCount)
            .mediumCount(mediumCount)
            .highCount(highCount)
            .urgentCount(urgentCount)
            // Tendance
            .weeklyCreated(trend.created)
            .weeklyCompleted(trend.completed)
            .weeklyLabels(trend.labels)
            // Retard
            .overdueTasks(overdueItems)
            .build();
    }

    // ── Helpers privés ────────────────────────────────────────

    private long countByPriority(User user, Priority priority) {
        return taskRepository
            .findByUserAndPriorityOrderByDueDateAsc(user, priority)
            .size();
    }

    /**
     * Calcule la tendance sur les 4 dernières semaines glissantes.
     *
     * Pour chaque semaine (de S-3 à cette semaine) :
     * - Compte les tâches CRÉÉES dans cette plage de dates
     * - Compte les tâches TERMINÉES dans cette plage de dates
     */
    private WeeklyTrend buildWeeklyTrend(User user) {
        List<Long>   created   = new ArrayList<>();
        List<Long>   completed = new ArrayList<>();
        List<String> labels    = new ArrayList<>();

        // Semaine courante = index 0, 3 semaines en arrière
        for (int weekOffset = 3; weekOffset >= 0; weekOffset--) {
            // Début de la semaine (lundi)
            LocalDateTime weekStart = LocalDate.now()
                .with(WeekFields.of(Locale.FRANCE).dayOfWeek(), 1)
                .minusWeeks(weekOffset)
                .atStartOfDay();

            // Fin de la semaine (dimanche 23:59:59)
            LocalDateTime weekEnd = weekStart.plusDays(6).withHour(23).withMinute(59);

            // Tâches créées cette semaine
            long createdCount = taskRepository
                .findByUserAndCreatedAtBetween(user, weekStart, weekEnd)
                .size();

            // Tâches terminées cette semaine
            // (créées dans la plage ET statut DONE au moment de la requête)
            long completedCount = taskRepository
                .findByUserAndCreatedAtBetween(user, weekStart, weekEnd)
                .stream()
                .filter(t -> t.getStatus() == TaskStatus.DONE)
                .count();

            created.add(createdCount);
            completed.add(completedCount);

            // Label : "S1", "S2", "S3", "S4" (ou la date si vous préférez)
            labels.add("S" + (4 - weekOffset));
        }

        return new WeeklyTrend(created, completed, labels);
    }

    /**
     * Construit la liste des tâches en retard pour le tableau Angular.
     * Calcule le nombre de jours de retard pour chaque tâche.
     */
    private List<AnalyticsDTO.OverdueTaskItem> buildOverdueItems(List<Task> tasks) {
        List<AnalyticsDTO.OverdueTaskItem> items = new ArrayList<>();

        for (Task task : tasks) {
            long daysLate = LocalDate.now().toEpochDay()
                - task.getDueDate().toEpochDay();

            items.add(AnalyticsDTO.OverdueTaskItem.builder()
                .id(task.getId())
                .title(task.getTitle())
                .priority(task.getPriority().name())
                .dueDate(task.getDueDate().format(DATE_FMT))
                .daysLate(daysLate)
                .build());
        }

        return items;
    }

    /** Récupère l'utilisateur connecté depuis le SecurityContext */
    private User getCurrentUser() {
        String email = SecurityContextHolder
            .getContext()
            .getAuthentication()
            .getName();
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé : " + email));
    }

    /** Record interne pour les données de tendance hebdomadaire */
    private record WeeklyTrend(
        List<Long>   created,
        List<Long>   completed,
        List<String> labels
    ) {}
}
