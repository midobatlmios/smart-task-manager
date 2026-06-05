package com.smarttask.scheduler;

import com.smarttask.ai.AiService;
import com.smarttask.ai.AiServiceException;
import com.smarttask.user.User;
import com.smarttask.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * TaskScheduler — Jobs planifiés Spring Boot
 *
 * Déclenche automatiquement l'analyse IA chaque matin à 8h00
 * pour tous les utilisateurs ayant des tâches actives.
 *
 * Prérequis : @EnableScheduling dans TaskManagerApplication.java
 * (déjà ajouté en Sprint 1 ✓)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TaskScheduler {

    private final AiService      aiService;
    private final UserRepository userRepository;

    /**
     * Analyse automatique quotidienne — tous les jours à 08h00
     *
     * Format cron : "seconde minute heure jour mois jour-semaine"
     *   0 0 8 * * *  =  chaque jour à 08:00:00
     *
     * Pour tester en développement, remplacer par :
     *   "0 * * * * *"  =  chaque minute (pratique pour déboguer)
     */
    @Scheduled(cron = "0 0 8 * * *")
    public void dailyAiAnalysis() {
        log.info("=== Analyse IA quotidienne démarrée ===");

        // Récupérer tous les utilisateurs enregistrés
        List<User> allUsers = userRepository.findAll();
        log.info("Analyse planifiée pour {} utilisateur(s)", allUsers.size());

        int success = 0;
        int skipped = 0;
        int errors  = 0;

        for (User user : allUsers) {
            try {
                // Déclencher l'analyse pour cet utilisateur
                // AiService ne fait rien si pas de tâches actives
                aiService.analyzeTasks(user);
                success++;
                log.debug("Analyse IA OK pour : {}", user.getEmail());

            } catch (AiServiceException e) {
                // Pas de tâches actives → normal, on skip silencieusement
                if (e.getMessage().contains("Aucune tâche active")) {
                    skipped++;
                } else {
                    // Vraie erreur API Claude → logger mais continuer
                    errors++;
                    log.warn("Erreur IA pour {} : {}", user.getEmail(), e.getMessage());
                }
            } catch (Exception e) {
                errors++;
                log.error("Erreur inattendue pour {} : {}", user.getEmail(), e.getMessage());
            }
        }

        log.info("=== Analyse IA quotidienne terminée — OK:{} / Skipped:{} / Errors:{} ===",
                 success, skipped, errors);
    }
}
