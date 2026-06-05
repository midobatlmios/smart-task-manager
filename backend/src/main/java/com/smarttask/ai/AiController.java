package com.smarttask.ai;

import com.smarttask.user.User;
import com.smarttask.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

/**
 * AiController — Endpoints REST pour l'Intelligence Artificielle
 *
 * ┌────────────────────────────────────────────────────────────┐
 * │  POST /api/ai/suggest   → Analyser les tâches avec Claude  │
 * └────────────────────────────────────────────────────────────┘
 *
 * Protégé par JWT (configuré dans SecurityConfig).
 * L'utilisateur connecté est extrait directement du token
 * via @AuthenticationPrincipal — pas besoin de le passer en body.
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Slf4j
public class AiController {

    private final AiService      aiService;
    private final UserRepository userRepository;

    /**
     * POST /api/ai/suggest
     *
     * Déclenche l'analyse IA de toutes les tâches actives
     * (statut TODO ou IN_PROGRESS) de l'utilisateur connecté.
     *
     * Flux complet :
     *   1. Extraire l'utilisateur connecté depuis le JWT
     *   2. Déléguer à AiService.analyzeTasks(user)
     *   3. AiService appelle Claude → parse → sauvegarde en MySQL
     *   4. Retourner les suggestions + le planning journalier
     *
     * Aucun body requis — l'identité vient du JWT.
     *
     * Réponse succès (200 OK) :
     * {
     *   "suggestions": [
     *     {
     *       "taskId": 1,
     *       "score": 9,
     *       "suggestion": "Tâche critique, déjà en retard de 2 jours...",
     *       "recommendedOrder": 1
     *     },
     *     {
     *       "taskId": 2,
     *       "score": 6,
     *       "suggestion": "Priorité normale, échéance dans 5 jours.",
     *       "recommendedOrder": 2
     *     }
     *   ],
     *   "dailyPlan": "Commencez par la tâche 1 car elle est urgente...",
     *   "analyzedCount": 2
     * }
     *
     * Réponse erreur (503 Service Unavailable) :
     * {
     *   "status": 503,
     *   "error": "Service IA indisponible",
     *   "message": "Clé API Anthropic invalide..."
     * }
     *
     * Réponse erreur (400 Bad Request) :
     * {
     *   "status": 400,
     *   "message": "Aucune tâche active à analyser."
     * }
     */
    @PostMapping("/suggest")
    public ResponseEntity<AiSuggestion.AnalysisResponse> suggestPriorities(
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("Analyse IA déclenchée par : {}", userDetails.getUsername());

        // Récupérer l'entité User complète depuis la base
        // (UserDetails ne contient que email + password + authorities)
        User currentUser = userRepository
            .findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        // Déléguer toute la logique à AiService
        AiSuggestion.AnalysisResponse response = aiService.analyzeTasks(currentUser);

        return ResponseEntity.ok(response);
    }
}
