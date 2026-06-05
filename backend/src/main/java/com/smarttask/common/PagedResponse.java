package com.smarttask.common;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * PagedResponse<T> — Réponse paginée générique
 *
 * Format retourné par GET /api/tasks (avec pagination) :
 * {
 *   "content": [ {...}, {...} ],
 *   "page": 0,
 *   "size": 10,
 *   "totalElements": 42,
 *   "totalPages": 5,
 *   "first": true,
 *   "last": false
 * }
 *
 * Angular lit ces champs pour afficher le MatPaginator.
 */
@Data
@Builder
public class PagedResponse<T> {

    /** La liste des éléments de la page courante */
    private List<T> content;

    /** Numéro de la page courante (commence à 0) */
    private int page;

    /** Nombre d'éléments par page */
    private int size;

    /** Nombre total d'éléments dans la base (toutes pages confondues) */
    private long totalElements;

    /** Nombre total de pages */
    private int totalPages;

    /** Vrai si c'est la première page */
    private boolean first;

    /** Vrai si c'est la dernière page */
    private boolean last;
}
