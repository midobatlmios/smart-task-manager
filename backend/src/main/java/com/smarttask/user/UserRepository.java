package com.smarttask.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository JPA pour l'entité User.
 * Spring génère automatiquement toutes les implémentations.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /** Trouver un utilisateur par email (utilisé par Spring Security) */
    Optional<User> findByEmail(String email);

    /** Vérifier si un email est déjà pris (inscription) */
    boolean existsByEmail(String email);

    /** Incrémenter les tentatives de connexion échouées */
    @Modifying
    @Query("UPDATE User u SET u.failedAttempts = u.failedAttempts + 1 WHERE u.email = :email")
    void incrementFailedAttempts(String email);

    /** Réinitialiser les tentatives après connexion réussie */
    @Modifying
    @Query("UPDATE User u SET u.failedAttempts = 0, u.accountLocked = false, u.lockTime = null WHERE u.email = :email")
    void resetFailedAttempts(String email);
}
