package com.smarttask.task;

import com.smarttask.common.PagedResponse;
import com.smarttask.common.ResourceNotFoundException;
import com.smarttask.user.User;
import com.smarttask.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * TaskService — Logique métier des tâches
 *
 * RÈGLE DE SÉCURITÉ FONDAMENTALE :
 * Chaque méthode récupère d'abord l'utilisateur connecté via
 * SecurityContextHolder, puis scope TOUTES les requêtes à cet utilisateur.
 * Un utilisateur ne peut JAMAIS voir ou modifier les tâches d'un autre.
 *
 * Méthodes disponibles :
 *   getAllTasks()         → liste toutes les tâches de l'user connecté
 *   getTaskById(id)      → retourne UNE tâche (doit appartenir à l'user)
 *   createTask(request)  → crée une nouvelle tâche
 *   updateTask(id, req)  → met à jour une tâche existante
 *   deleteTask(id)       → supprime une tâche
 *   updateStatus(id, s)  → change le statut (drag-and-drop Kanban)
 *   getOverdueTasks()    → tâches dont la date d'échéance est dépassée
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional  // Toutes les méthodes publiques s'exécutent dans une transaction
public class TaskService {

    private final TaskRepository    taskRepository;
    private final TagRepository     tagRepository;
    private final UserRepository    userRepository;
    private final TaskMapper        taskMapper;

    // ═══════════════════════════════════════
    // READ
    // ═══════════════════════════════════════

    /**
     * Retourne toutes les tâches de l'utilisateur connecté.
     * Triées par date de création décroissante (les plus récentes en premier).
     */
    @Transactional(readOnly = true)
    public List<TaskDTO.Response> getAllTasks() {
        User currentUser = getCurrentUser();

        return taskRepository
            .findByUserOrderByCreatedAtDesc(currentUser)
            .stream()
            .map(taskMapper::toResponse)
            .collect(Collectors.toList());
    }

    /**
     * Retourne UNE tâche par son ID.
     * Lance ResourceNotFoundException si la tâche n'existe pas
     * OU n'appartient pas à l'utilisateur connecté.
     */
    @Transactional(readOnly = true)
    public TaskDTO.Response getTaskById(Long id) {
        User currentUser = getCurrentUser();

        Task task = taskRepository
            .findByIdAndUser(id, currentUser)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Tâche non trouvée avec l'id : " + id
            ));

        return taskMapper.toResponse(task);
    }

    /**
     * Retourne les tâches filtrées par statut.
     * Utilisé pour remplir les colonnes du Kanban.
     */
    @Transactional(readOnly = true)
    public List<TaskDTO.Response> getTasksByStatus(TaskStatus status) {
        User currentUser = getCurrentUser();

        return taskRepository
            .findByUserAndStatusOrderByCreatedAtDesc(currentUser, status)
            .stream()
            .map(taskMapper::toResponse)
            .collect(Collectors.toList());
    }

    /**
     * Retourne les tâches en retard (dueDate dépassée + pas DONE).
     * Utilisé par le Dashboard et le badge "En retard" du Kanban.
     */
    @Transactional(readOnly = true)
    public List<TaskDTO.Response> getOverdueTasks() {
        User currentUser = getCurrentUser();

        return taskRepository
            .findOverdueTasks(currentUser, LocalDate.now())
            .stream()
            .map(taskMapper::toResponse)
            .collect(Collectors.toList());
    }
    @Transactional(readOnly = true)
    public PagedResponse<TaskDTO.Response> getFilteredTasks(TaskFilterRequest filters) {
        User currentUser = getCurrentUser();

        Specification<Task> spec = TaskSpecification.build(currentUser, filters);

        Pageable pageable = PageRequest.of(
                filters.getPage(),
                Math.min(filters.getSize(), 50),
                filters.toSort()
        );

        Page<Task> taskPage = taskRepository.findAll(spec, pageable);

        List<TaskDTO.Response> content = taskPage.getContent()
                .stream()
                .map(taskMapper::toResponse)
                .collect(Collectors.toList());

        return PagedResponse.<TaskDTO.Response>builder()
                .content(content)
                .page(taskPage.getNumber())
                .size(taskPage.getSize())
                .totalElements(taskPage.getTotalElements())
                .totalPages(taskPage.getTotalPages())
                .first(taskPage.isFirst())
                .last(taskPage.isLast())
                .build();
    }
    @Transactional(readOnly = true)
    public TaskStatsDTO getTaskStats() {
        User currentUser = getCurrentUser();
        long total      = taskRepository.countByUser(currentUser);
        long todo       = taskRepository.countByUserAndStatus(currentUser, TaskStatus.TODO);
        long inProgress = taskRepository.countByUserAndStatus(currentUser, TaskStatus.IN_PROGRESS);
        long done       = taskRepository.countByUserAndStatus(currentUser, TaskStatus.DONE);
        long overdue    = taskRepository.findOverdueTasks(currentUser, LocalDate.now()).size();
        int  completion = total > 0 ? (int) ((done * 100) / total) : 0;

        return TaskStatsDTO.builder()
                .total(total).todo(todo).inProgress(inProgress)
                .done(done).overdue(overdue).completionRate(completion)
                .build();
    }

    // ═══════════════════════════════════════
    // CREATE
    // ═══════════════════════════════════════

    /**
     * Crée une nouvelle tâche pour l'utilisateur connecté.
     *
     * Flux :
     * 1. Récupérer l'utilisateur connecté depuis le SecurityContext
     * 2. Construire l'entité Task depuis le DTO
     * 3. Résoudre les tags (créer si inexistants)
     * 4. Sauvegarder en base
     * 5. Retourner le DTO de réponse
     */
    public TaskDTO.Response createTask(TaskDTO.Request request) {
        User currentUser = getCurrentUser();

        // Construire la tâche
        Task task = Task.builder()
            .user(currentUser)
            .title(request.getTitle().trim())
            .description(request.getDescription())
            .status(request.getStatus() != null ? request.getStatus() : TaskStatus.TODO)
            .priority(request.getPriority() != null ? request.getPriority() : Priority.MEDIUM)
            .dueDate(request.getDueDate())
            .tags(new HashSet<>())
            .build();

        // Résoudre les tags
        if (request.getTags() != null && !request.getTags().isEmpty()) {
            Set<Tag> resolvedTags = resolveTags(request.getTags(), currentUser);
            task.setTags(resolvedTags);
        }

        Task saved = taskRepository.save(task);
        log.info("Tâche créée [id={}] par [user={}]", saved.getId(), currentUser.getEmail());

        return taskMapper.toResponse(saved);
    }

    // ═══════════════════════════════════════
    // UPDATE
    // ═══════════════════════════════════════

    /**
     * Met à jour une tâche existante (tous les champs).
     * Utilisé par le modal d'édition Angular.
     */
    public TaskDTO.Response updateTask(Long id, TaskDTO.Request request) {
        User currentUser = getCurrentUser();

        // Vérifier que la tâche existe et appartient à l'user
        Task task = taskRepository
            .findByIdAndUser(id, currentUser)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Tâche non trouvée avec l'id : " + id
            ));

        // Appliquer les modifications via le mapper
        taskMapper.updateEntityFromRequest(task, request);

        // Mettre à jour les tags
        if (request.getTags() != null) {
            Set<Tag> resolvedTags = resolveTags(request.getTags(), currentUser);
            task.setTags(resolvedTags);
        }

        Task updated = taskRepository.save(task);
        log.info("Tâche modifiée [id={}] par [user={}]", id, currentUser.getEmail());

        return taskMapper.toResponse(updated);
    }

    /**
     * Met à jour UNIQUEMENT le statut d'une tâche.
     * Appelé par le drag-and-drop du Kanban Angular :
     *   PATCH /api/tasks/{id}/status  { "status": "IN_PROGRESS" }
     */
    public TaskDTO.Response updateStatus(Long id, TaskStatus newStatus) {
        User currentUser = getCurrentUser();

        Task task = taskRepository
            .findByIdAndUser(id, currentUser)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Tâche non trouvée avec l'id : " + id
            ));

        TaskStatus oldStatus = task.getStatus();
        task.updateStatus(newStatus);  // méthode métier de l'entité
        taskRepository.save(task);

        log.info("Statut tâche [id={}] : {} → {} par [user={}]",
                 id, oldStatus, newStatus, currentUser.getEmail());

        return taskMapper.toResponse(task);
    }

    // ═══════════════════════════════════════
    // DELETE
    // ═══════════════════════════════════════

    /**
     * Supprime définitivement une tâche.
     * Vérification que la tâche appartient à l'utilisateur avant suppression.
     */
    public void deleteTask(Long id) {
        User currentUser = getCurrentUser();

        Task task = taskRepository
            .findByIdAndUser(id, currentUser)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Tâche non trouvée avec l'id : " + id
            ));

        taskRepository.delete(task);
        log.info("Tâche supprimée [id={}] par [user={}]", id, currentUser.getEmail());
    }

    // ═══════════════════════════════════════
    // HELPERS PRIVÉS
    // ═══════════════════════════════════════

    /**
     * Récupère l'utilisateur connecté depuis le SecurityContext Spring.
     *
     * Le SecurityContext est alimenté par JwtAuthFilter à chaque requête.
     * Il contient l'objet User (qui implémente UserDetails) extrait du JWT.
     *
     * Grâce à cela, toutes les méthodes du service connaissent
     * automatiquement l'utilisateur qui fait la requête.
     */
    private User getCurrentUser() {
        String email = SecurityContextHolder
            .getContext()
            .getAuthentication()
            .getName();  // getName() retourne le username = email

        return userRepository
            .findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Utilisateur non trouvé : " + email
            ));
    }

    /**
     * Résout une liste de noms de tags en entités Tag.
     *
     * Pour chaque nom :
     * - Si le tag existe déjà pour cet utilisateur → le réutiliser
     * - Sinon → créer un nouveau Tag et le persister
     *
     * Cela évite les doublons et garantit que chaque user
     * a son propre jeu de tags indépendant.
     *
     * RÈGLE MÉTIER : max 10 tags par tâche
     */
    private Set<Tag> resolveTags(Set<String> tagNames, User user) {
        // Limiter à 10 tags par tâche
        Set<String> limitedNames = tagNames.stream()
            .limit(10)
            .collect(Collectors.toSet());

        Set<Tag> tags = new HashSet<>();

        for (String name : limitedNames) {
            String trimmedName = name.trim().toLowerCase();
            if (trimmedName.isEmpty()) continue;

            // Chercher si le tag existe déjà, sinon créer
            Tag tag = tagRepository
                .findByNameAndUser(trimmedName, user)
                .orElseGet(() -> tagRepository.save(
                    Tag.builder()
                        .name(trimmedName)
                        .user(user)
                        .build()
                ));

            tags.add(tag);
        }

        return tags;
    }
}
