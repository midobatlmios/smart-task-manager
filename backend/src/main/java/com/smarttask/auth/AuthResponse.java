package com.smarttask.auth;

import com.smarttask.user.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Réponse des endpoints /auth/register et /auth/login
 * Contient le token JWT + les infos de l'utilisateur connecté
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    /** Access token JWT (durée : 24h) */
    private String token;

    /** Type du token — toujours "Bearer" */
    @Builder.Default
    private String tokenType = "Bearer";

    /** Expiry en secondes depuis maintenant (86400 = 24h) */
    private long expiresIn;

    /** Informations de l'utilisateur connecté */
    private UserInfo user;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserInfo {
        private Long id;
        private String fullName;
        private String email;
        private Role role;
    }
}
