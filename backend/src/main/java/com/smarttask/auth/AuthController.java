package com.smarttask.auth;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * AuthController — Endpoints publics d'authentification
 *
 * POST /api/auth/register → créer un compte
 * POST /api/auth/login    → se connecter + recevoir JWT
 *
 * Ces routes sont déclarées publiques dans SecurityConfig.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Inscription d'un nouvel utilisateur
     * Body : { "fullName": "...", "email": "...", "password": "..." }
     * Retour : 201 Created + { "token": "...", "refreshToken": "...", "user": {...} }
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(authService.register(request));
    }

    /**
     * Connexion avec email + mot de passe
     * Body : { "email": "...", "password": "..." }
     * Retour : 200 OK + { "token": "...", "refreshToken": "...", "user": {...} }
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
