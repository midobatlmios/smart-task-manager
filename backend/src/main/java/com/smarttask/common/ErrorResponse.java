package com.smarttask.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Format JSON standard pour toutes les erreurs de l'API
 *
 * Exemple de réponse 400 :
 * {
 *   "status": 400,
 *   "error": "Validation échouée",
 *   "message": "Vérifiez les champs du formulaire",
 *   "fieldErrors": { "email": "Format d'email invalide" },
 *   "timestamp": "2025-05-18T10:30:00"
 * }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    private int status;
    private String error;
    private String message;
    private Map<String, String> fieldErrors; // null si pas d'erreurs de champs
    private LocalDateTime timestamp;
}
