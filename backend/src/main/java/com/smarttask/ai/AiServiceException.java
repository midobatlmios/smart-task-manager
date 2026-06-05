package com.smarttask.ai;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * AiServiceException — Exception levée quand l'appel à Claude échoue
 *
 * Cas couverts :
 * - Clé API invalide (401)
 * - Quota dépassé (429)
 * - Aucune tâche active à analyser
 * - Parsing de la réponse impossible
 * - Timeout ou erreur réseau
 *
 * Capturée par GlobalExceptionHandler → retourne HTTP 503
 */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class AiServiceException extends RuntimeException {
    public AiServiceException(String message) {
        super(message);
    }
}
