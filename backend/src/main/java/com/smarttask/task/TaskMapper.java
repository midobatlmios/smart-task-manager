package com.smarttask.task;

import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * TaskMapper — Convertit entre entité Task et TaskDTO
 *
 * Centraliser la conversion ici évite de dupliquer
 * la logique dans le Service et le Controller.
 */
@Component
public class TaskMapper {

    /**
     * Convertit une entité Task en TaskDTO.Response
     * (utilisé pour retourner les tâches via l'API)
     */
    public TaskDTO.Response toResponse(Task task) {
        // Extraire les noms des tags
        Set<String> tagNames = task.getTags()
            .stream()
            .map(Tag::getName)
            .collect(Collectors.toSet());

        return TaskDTO.Response.builder()
            .id(task.getId())
            .title(task.getTitle())
            .description(task.getDescription())
            .status(task.getStatus())
            .priority(task.getPriority())
            .dueDate(task.getDueDate())
            .tags(tagNames)
            .aiPriorityScore(task.getAiPriorityScore())
            .aiSuggestion(task.getAiSuggestion())
            .aiAnalyzedAt(task.getAiAnalyzedAt())
            .overdue(task.isOverdue())  // méthode métier de l'entité
            .createdAt(task.getCreatedAt())
            .updatedAt(task.getUpdatedAt())
            .build();
    }

    /**
     * Applique les champs d'un TaskDTO.Request sur une entité Task existante.
     * (utilisé pour PUT /tasks/{id})
     *
     * Note : les tags sont gérés séparément dans TaskService
     * car ils nécessitent un accès au TagRepository.
     */
    public void updateEntityFromRequest(Task task, TaskDTO.Request request) {
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());

        // Appliquer le statut si fourni, sinon garder l'actuel
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
        }

        // Appliquer la priorité si fournie, sinon garder l'actuelle
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }

        task.setDueDate(request.getDueDate());
    }
}
