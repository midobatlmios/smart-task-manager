package com.smarttask.task;

/**
 * Niveaux de priorité d'une tâche (défini par l'utilisateur)
 * Le score IA (1-10) est distinct et calculé par Claude
 */
public enum Priority {
    LOW,     // Faible
    MEDIUM,  // Moyen (par défaut)
    HIGH,    // Élevé
    URGENT   // Critique
}
