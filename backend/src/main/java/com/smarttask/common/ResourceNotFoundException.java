package com.smarttask.common;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Exception levée quand une ressource n'est pas trouvée (404)
 * Utilisée par TaskService, AiService, etc.
 *
 * Exemple :
 *   throw new ResourceNotFoundException("Tâche non trouvée avec l'id : " + id);
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
