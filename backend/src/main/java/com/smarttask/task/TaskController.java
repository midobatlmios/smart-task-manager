package com.smarttask.task;

import com.smarttask.common.PagedResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * TaskController — Endpoints REST pour la gestion des tâches
 *
 * Toutes les routes sont protégées par JWT (configuré dans SecurityConfig).
 * L'utilisateur connecté est identifié dans TaskService via le SecurityContext.
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  GET    /api/tasks              → liste filtrée + paginée       │
 * │  GET    /api/tasks/all          → liste complète (Kanban)       │
 * │  GET    /api/tasks/{id}         → une tâche                     │
 * │  GET    /api/tasks/overdue      → tâches en retard              │
 * │  GET    /api/tasks/stats        → statistiques dashboard        │
 * │  POST   /api/tasks              → créer une tâche               │
 * │  PUT    /api/tasks/{id}         → modifier une tâche            │
 * │  PATCH  /api/tasks/{id}/status  → changer statut (Kanban)       │
 * │  DELETE /api/tasks/{id}         → supprimer une tâche           │
 * └─────────────────────────────────────────────────────────────────┘
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    // ═══════════════════════════════════════
    // GET — Lecture
    // ═══════════════════════════════════════

    /**
     * GET /api/tasks
     * Liste les tâches avec filtres optionnels et pagination.
     * Utilisé par la vue Liste (tableau Angular Material).
     *
     * Query params optionnels :
     *   status      = TODO | IN_PROGRESS | DONE
     *   priority    = LOW | MEDIUM | HIGH | URGENT
     *   search      = texte libre (titre + description)
     *   tag         = nom du tag (ex: "pfe")
     *   overdueOnly = true | false
     *   page        = 0 (défaut)
     *   size        = 10 (défaut, max 50)
     *   sortBy      = createdAt | dueDate | priority | title
     *   sortDir     = desc (défaut) | asc
     *
     * Exemples :
     *   GET /api/tasks?status=TODO&priority=HIGH
     *   GET /api/tasks?search=rapport&page=1&size=25
     *   GET /api/tasks?tag=pfe&sortBy=dueDate&sortDir=asc
     */
    @GetMapping
    public ResponseEntity<PagedResponse<TaskDTO.Response>> getTasks(
            TaskFilterRequest filters) {
        return ResponseEntity.ok(taskService.getFilteredTasks(filters));
    }

    /**
     * GET /api/tasks/all
     * Retourne TOUTES les tâches sans pagination.
     * Utilisé par le tableau Kanban Angular (besoin de toutes les cartes d'un coup).
     */
    @GetMapping("/all")
    public ResponseEntity<List<TaskDTO.Response>> getAllTasks() {
        return ResponseEntity.ok(taskService.getAllTasks());
    }

    /**
     * GET /api/tasks/overdue
     * Retourne uniquement les tâches en retard (dueDate dépassée + pas DONE).
     * Utilisé par le Dashboard et le badge "En retard" du Kanban.
     */
    @GetMapping("/overdue")
    public ResponseEntity<List<TaskDTO.Response>> getOverdueTasks() {
        return ResponseEntity.ok(taskService.getOverdueTasks());
    }

    /**
     * GET /api/tasks/stats
     * Retourne les statistiques agrégées pour le Dashboard Analytics.
     * Utilisé par les KPI cards et les graphiques Chart.js.
     */
    @GetMapping("/stats")
    public ResponseEntity<TaskStatsDTO> getStats() {
        return ResponseEntity.ok(taskService.getTaskStats());
    }

    /**
     * GET /api/tasks/{id}
     * Retourne une tâche par son ID.
     * Retourne 404 si la tâche n'existe pas ou n'appartient pas à l'utilisateur.
     */
    @GetMapping("/{id}")
    public ResponseEntity<TaskDTO.Response> getTaskById(@PathVariable Long id) {
        return ResponseEntity.ok(taskService.getTaskById(id));
    }

    // ═══════════════════════════════════════
    // POST — Création
    // ═══════════════════════════════════════

    /**
     * POST /api/tasks
     * Crée une nouvelle tâche pour l'utilisateur connecté.
     *
     * Body (JSON) :
     * {
     *   "title": "Finir le rapport PFE",       ← obligatoire
     *   "description": "Chapitre 3 et 4",      ← optionnel
     *   "status": "TODO",                       ← optionnel (défaut: TODO)
     *   "priority": "HIGH",                     ← optionnel (défaut: MEDIUM)
     *   "dueDate": "2025-06-15",                ← optionnel
     *   "tags": ["pfe", "urgent"]               ← optionnel
     * }
     *
     * Retourne 201 Created + la tâche créée.
     */
    @PostMapping
    public ResponseEntity<TaskDTO.Response> createTask(
            @Valid @RequestBody TaskDTO.Request request) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(taskService.createTask(request));
    }

    // ═══════════════════════════════════════
    // PUT — Mise à jour complète
    // ═══════════════════════════════════════

    /**
     * PUT /api/tasks/{id}
     * Met à jour tous les champs d'une tâche existante.
     * Utilisé par le modal d'édition Angular.
     *
     * Retourne 200 OK + la tâche mise à jour.
     * Retourne 404 si tâche introuvable ou non autorisée.
     */
    @PutMapping("/{id}")
    public ResponseEntity<TaskDTO.Response> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody TaskDTO.Request request) {
        return ResponseEntity.ok(taskService.updateTask(id, request));
    }

    // ═══════════════════════════════════════
    // PATCH — Mise à jour partielle du statut
    // ═══════════════════════════════════════

    /**
     * PATCH /api/tasks/{id}/status
     * Met à jour UNIQUEMENT le statut d'une tâche.
     * Appelé automatiquement par le drag-and-drop du Kanban Angular.
     *
     * Body (JSON) :
     * { "status": "IN_PROGRESS" }
     *
     * Transitions autorisées :
     *   TODO        → IN_PROGRESS, DONE
     *   IN_PROGRESS → TODO, DONE
     *   DONE        → TODO, IN_PROGRESS  (réouverture autorisée)
     *
     * Retourne 200 OK + la tâche avec le nouveau statut.
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<TaskDTO.Response> updateStatus(
            @PathVariable Long id,
            @RequestBody TaskDTO.StatusUpdate statusUpdate) {
        return ResponseEntity.ok(
            taskService.updateStatus(id, statusUpdate.getStatus())
        );
    }

    // ═══════════════════════════════════════
    // DELETE — Suppression
    // ═══════════════════════════════════════

    /**
     * DELETE /api/tasks/{id}
     * Supprime définitivement une tâche.
     * Angular demande une confirmation à l'utilisateur avant d'appeler cet endpoint.
     *
     * Retourne 204 No Content si succès.
     * Retourne 404 si tâche introuvable ou non autorisée.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id) {
        taskService.deleteTask(id);
        return ResponseEntity.noContent().build();  // 204
    }
}
