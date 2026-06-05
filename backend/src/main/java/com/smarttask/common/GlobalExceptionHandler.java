package com.smarttask.common;

import com.smarttask.ai.AiServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Gestionnaire global des exceptions — retourne des erreurs JSON propres
 *
 * Sans ce handler, Spring retourne des HTML d'erreur illisibles.
 * Toutes les exceptions remontent ici et sont transformées en JSON.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ── Validation des champs (@Valid) ────────────────────────
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            fieldErrors.put(fieldName, message);
        });

        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse.builder()
                .status(400)
                .error("Validation échouée")
                .message("Vérifiez les champs du formulaire")
                .fieldErrors(fieldErrors)
                .timestamp(LocalDateTime.now())
                .build());
    }

    // ── Email déjà pris ───────────────────────────────────────
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex) {
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse.builder()
                .status(400)
                .error("Requête invalide")
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .build());
    }

    // ── Mauvais identifiants ──────────────────────────────────
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(
            BadCredentialsException ex) {
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(ErrorResponse.builder()
                .status(401)
                .error("Non autorisé")
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .build());
    }

    // ── Compte verrouillé ─────────────────────────────────────
    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ErrorResponse> handleLocked(LockedException ex) {
        return ResponseEntity
            .status(HttpStatus.FORBIDDEN)
            .body(ErrorResponse.builder()
                .status(403)
                .error("Compte verrouillé")
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .build());
    }

    // ── Ressource non trouvée ─────────────────────────────────
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            ResourceNotFoundException ex) {
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse.builder()
                .status(404)
                .error("Ressource introuvable")
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .build());
    }

    // ── Erreur générique ──────────────────────────────────────
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("Erreur inattendue : {}", ex.getMessage(), ex);
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse.builder()
                .status(500)
                .error("Erreur interne du serveur")
                .message("Une erreur inattendue s'est produite")
                .timestamp(LocalDateTime.now())
                .build());
    }
    @ExceptionHandler(AiServiceException.class)
    public ResponseEntity<ErrorResponse> handleAiError(AiServiceException ex) {
        return ResponseEntity.status(503).body(ErrorResponse.builder()
                .status(503).error("Service IA indisponible")
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now()).build());
    }
}
