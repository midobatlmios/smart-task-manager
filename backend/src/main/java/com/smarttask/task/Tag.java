package com.smarttask.task;

import com.smarttask.user.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Entité Tag — Étiquette personnalisée associée aux tâches
 * Chaque tag appartient à un utilisateur (pas de partage inter-users)
 * Relation many-to-many avec Task via la table task_tags
 */
@Entity
@Table(name = "tags",
       uniqueConstraints = @UniqueConstraint(columnNames = {"name", "user_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le nom du tag est obligatoire")
    @Size(max = 50, message = "Le tag ne peut pas dépasser 50 caractères")
    @Column(nullable = false, length = 50)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}
