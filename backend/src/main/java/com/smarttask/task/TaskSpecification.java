package com.smarttask.task;

import com.smarttask.user.User;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * TaskSpecification — Filtres dynamiques JPA (Criteria API)
 *
 * Permet de combiner n'importe quelle combinaison de filtres
 * sans écrire une requête SQL pour chaque cas.
 *
 * Principe :
 *   Specification<Task> spec = TaskSpecification.build(user, filters);
 *   taskRepository.findAll(spec, pageable);
 *
 * Chaque condition est un Predicate ajouté à la liste.
 * Tous les Predicates sont combinés avec AND.
 */
public class TaskSpecification implements Specification<Task> {

    private final User             user;
    private final TaskFilterRequest filters;

    private TaskSpecification(User user, TaskFilterRequest filters) {
        this.user    = user;
        this.filters = filters;
    }

    /**
     * Point d'entrée statique — crée la Specification depuis le filtre.
     * Utilisation : TaskSpecification.build(user, filters)
     */
    public static Specification<Task> build(User user, TaskFilterRequest filters) {
        return new TaskSpecification(user, filters);
    }

    @Override
    public Predicate toPredicate(Root<Task> root,
                                  CriteriaQuery<?> query,
                                  CriteriaBuilder cb) {

        List<Predicate> predicates = new ArrayList<>();

        // ── OBLIGATOIRE : toujours filtrer par utilisateur connecté ──
        // RÈGLE DE SÉCURITÉ : un user ne voit que SES tâches
        predicates.add(cb.equal(root.get("user"), user));

        // ── Filtre statut ────────────────────────────────────────────
        // ?status=TODO  → WHERE status = 'TODO'
        if (filters.getStatus() != null) {
            predicates.add(cb.equal(root.get("status"), filters.getStatus()));
        }

        // ── Filtre priorité ──────────────────────────────────────────
        // ?priority=HIGH  → WHERE priority = 'HIGH'
        if (filters.getPriority() != null) {
            predicates.add(cb.equal(root.get("priority"), filters.getPriority()));
        }

        // ── Recherche texte libre (titre + description) ──────────────
        // ?search=rapport  → WHERE LOWER(title) LIKE '%rapport%'
        //                    OR  LOWER(description) LIKE '%rapport%'
        if (filters.getSearch() != null && !filters.getSearch().isBlank()) {
            String pattern = "%" + filters.getSearch().toLowerCase().trim() + "%";
            Predicate titleMatch       = cb.like(cb.lower(root.get("title")),       pattern);
            Predicate descriptionMatch = cb.like(cb.lower(root.get("description")), pattern);
            predicates.add(cb.or(titleMatch, descriptionMatch));
        }

        // ── Filtre par tag ───────────────────────────────────────────
        // ?tag=pfe  → JOIN task_tags WHERE tag.name = 'pfe'
        if (filters.getTag() != null && !filters.getTag().isBlank()) {
            // Faire un JOIN sur la collection de tags
            Join<Task, Tag> tagJoin = root.join("tags", JoinType.INNER);
            predicates.add(cb.equal(
                cb.lower(tagJoin.get("name")),
                filters.getTag().toLowerCase().trim()
            ));
            // Éviter les doublons si une tâche a plusieurs tags correspondants
            query.distinct(true);
        }

        // ── Filtre tâches en retard ──────────────────────────────────
        // ?overdueOnly=true  → WHERE dueDate < TODAY AND status != 'DONE'
        if (Boolean.TRUE.equals(filters.getOverdueOnly())) {
            predicates.add(cb.lessThan(root.get("dueDate"), LocalDate.now()));
            predicates.add(cb.notEqual(root.get("status"), TaskStatus.DONE));
        }

        // Combiner tous les filtres avec AND
        return cb.and(predicates.toArray(new Predicate[0]));
    }
}
