package com.smarttask.task;

import com.smarttask.user.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * TaskRepository — Accès base de données pour les tâches
 *
 * Étend deux interfaces :
 * - JpaRepository      : save, findById, findAll, delete (auto-généré)
 * - JpaSpecificationExecutor : requêtes dynamiques avec filtres (Sprint T11)
 */
@Repository
public interface TaskRepository
        extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    // ── Requêtes de base ──────────────────────────────────────

    /**
     * Toutes les tâches d'un utilisateur, triées par date de création décroissante.
     * Utilisé pour la vue liste complète.
     */
    List<Task> findByUserOrderByCreatedAtDesc(User user);

    /**
     * Toutes les tâches d'un utilisateur avec pagination.
     * Utilisé pour la vue liste paginée.
     */
    Page<Task> findByUser(User user, Pageable pageable);

    /**
     * Trouver une tâche par ID ET utilisateur.
     * Empêche un utilisateur d'accéder aux tâches d'un autre.
     * RÈGLE MÉTIER : une tâche appartient exclusivement à son créateur.
     */
    Optional<Task> findByIdAndUser(Long id, User user);

    // ── Requêtes filtrées ─────────────────────────────────────

    /**
     * Tâches filtrées par statut pour un utilisateur.
     * Utilisé pour remplir les colonnes du Kanban (TODO, IN_PROGRESS, DONE).
     */
    List<Task> findByUserAndStatusOrderByCreatedAtDesc(User user, TaskStatus status);

    /**
     * Tâches filtrées par priorité pour un utilisateur.
     */
    List<Task> findByUserAndPriorityOrderByDueDateAsc(User user, Priority priority);

    /**
     * Tâches en retard pour un utilisateur :
     * dueDate < aujourd'hui ET status != DONE
     *
     * Utilisé pour :
     * - Le badge "En retard" sur les cartes Kanban
     * - La section "Tâches en retard" du Dashboard (Sprint 3)
     */
    @Query("""
        SELECT t FROM Task t
        WHERE t.user = :user
          AND t.dueDate < :today
          AND t.status != 'DONE'
        ORDER BY t.dueDate ASC
    """)
    List<Task> findOverdueTasks(@Param("user") User user,
                                @Param("today") LocalDate today);

    /**
     * Tâches actives (pas encore terminées) pour l'analyse IA.
     * Utilisé par AiService au Sprint 3.
     */
    @Query("""
        SELECT t FROM Task t
        WHERE t.user = :user
          AND t.status IN ('TODO', 'IN_PROGRESS')
        ORDER BY t.priority DESC, t.dueDate ASC NULLS LAST
    """)
    List<Task> findActiveTasksForAiAnalysis(@Param("user") User user);

    // ── Statistiques pour le Dashboard ───────────────────────

    /** Nombre de tâches par statut — utilisé pour le graphique donut */
    long countByUserAndStatus(User user, TaskStatus status);

    /** Nombre total de tâches d'un utilisateur */
    long countByUser(User user);

    /**
     * Tâches créées dans une plage de dates — utilisé pour le graphique
     * "Tendance hebdomadaire" du Dashboard au Sprint 3.
     */
    @Query("""
        SELECT t FROM Task t
        WHERE t.user = :user
          AND t.createdAt >= :from
          AND t.createdAt <= :to
    """)
    List<Task> findByUserAndCreatedAtBetween(@Param("user") User user,
                                              @Param("from") java.time.LocalDateTime from,
                                              @Param("to") java.time.LocalDateTime to);
}
