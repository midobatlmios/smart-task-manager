package com.smarttask.task;

import lombok.Data;
import org.springframework.data.domain.Sort;

/**
 * TaskFilterRequest — Paramètres de filtre et pagination pour GET /api/tasks
 *
 * Tous les champs sont optionnels.
 * Spring MVC les mappe automatiquement depuis les query params :
 *
 * Exemple d'URL :
 * GET /api/tasks?status=TODO&priority=HIGH&search=rapport&tag=pfe&page=0&size=10&sortBy=dueDate&sortDir=asc
 */
@Data
public class TaskFilterRequest {

    // ── Filtres ───────────────────────────────────────────────

    /** Filtrer par statut : TODO | IN_PROGRESS | DONE */
    private TaskStatus status;

    /** Filtrer par priorité : LOW | MEDIUM | HIGH | URGENT */
    private Priority priority;

    /** Recherche texte libre dans le titre et la description */
    private String search;

    /** Filtrer par nom de tag : ex. "pfe" */
    private String tag;

    /** Afficher uniquement les tâches en retard */
    private Boolean overdueOnly;

    // ── Pagination ────────────────────────────────────────────

    /** Numéro de page (commence à 0) */
    private int page = 0;

    /** Nombre de tâches par page : 10 | 25 | 50 */
    private int size = 10;

    // ── Tri ───────────────────────────────────────────────────

    /**
     * Champ de tri : createdAt | dueDate | priority | title
     * Valeur par défaut : createdAt
     */
    private String sortBy = "createdAt";

    /**
     * Direction du tri : asc | desc
     * Valeur par défaut : desc (les plus récentes en premier)
     */
    private String sortDir = "desc";

    // ── Helper ────────────────────────────────────────────────

    /** Construit un objet Sort Spring Data depuis sortBy + sortDir */
    public Sort toSort() {
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir)
            ? Sort.Direction.ASC
            : Sort.Direction.DESC;

        // Valider le champ de tri pour éviter les injections
        String safeField = switch (sortBy) {
            case "dueDate"   -> "dueDate";
            case "priority"  -> "priority";
            case "title"     -> "title";
            case "updatedAt" -> "updatedAt";
            default          -> "createdAt";
        };

        return Sort.by(direction, safeField);
    }
}
