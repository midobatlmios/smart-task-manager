package com.smarttask.task;

import com.smarttask.user.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Entité Task — Tâche du Smart Task Manager
 *
 * Contient les données métier + les champs IA (score, suggestion, date d'analyse).
 * Liée à un User (propriétaire) et à des Tags (many-to-many).
 */
@Entity
@Table(name = "tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Propriétaire ──────────────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // ── Données de la tâche ───────────────────────────────────
    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 255, message = "Le titre ne peut pas dépasser 255 caractères")
    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private TaskStatus status = TaskStatus.TODO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private Priority priority = Priority.MEDIUM;

    @Column(name = "due_date")
    private LocalDate dueDate;

    // ── Tags (many-to-many) ───────────────────────────────────
    @ManyToMany(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
        name = "task_tags",
        joinColumns        = @JoinColumn(name = "task_id"),
        inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    @Builder.Default
    private Set<Tag> tags = new HashSet<>();

    // ── Champs Intelligence Artificielle ─────────────────────
    /** Score de priorité attribué par Claude (1 = faible, 10 = critique) */
    @Column(name = "ai_priority_score")
    private Integer aiPriorityScore;

    /** Explication textuelle de Claude pour ce score */
    @Column(name = "ai_suggestion", columnDefinition = "TEXT")
    private String aiSuggestion;

    /** Horodatage de la dernière analyse IA */
    @Column(name = "ai_analyzed_at")
    private LocalDateTime aiAnalyzedAt;

    // ── Horodatage ────────────────────────────────────────────
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ── Hooks JPA ─────────────────────────────────────────────
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ── Méthodes métier ───────────────────────────────────────

    /**
     * Une tâche est "en retard" si :
     * - Elle a une date d'échéance
     * - Cette date est dans le passé
     * - Elle n'est pas terminée
     */
    public boolean isOverdue() {
        return dueDate != null
            && dueDate.isBefore(LocalDate.now())
            && status != TaskStatus.DONE;
    }

    /** Met à jour le statut et l'horodatage de modification */
    public void updateStatus(TaskStatus newStatus) {
        this.status = newStatus;
        this.updatedAt = LocalDateTime.now();
    }

    /** Met à jour les données IA après une analyse Claude */
    public void applyAiAnalysis(Integer score, String suggestion) {
        this.aiPriorityScore = score;
        this.aiSuggestion = suggestion;
        this.aiAnalyzedAt = LocalDateTime.now();
    }
}
