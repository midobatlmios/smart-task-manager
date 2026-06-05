package com.smarttask.task;

import com.smarttask.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * TagRepository — Accès base de données pour les tags
 */
@Repository
public interface TagRepository extends JpaRepository<Tag, Long> {

    /**
     * Trouver un tag par nom et utilisateur.
     * Utilisé pour éviter de créer des doublons.
     * (un même utilisateur ne peut pas avoir deux tags "pfe")
     */
    Optional<Tag> findByNameAndUser(String name, User user);

    /**
     * Tous les tags d'un utilisateur.
     * Utilisé pour peupler le filtre par tag dans Angular.
     */
    List<Tag> findByUserOrderByNameAsc(User user);
}
