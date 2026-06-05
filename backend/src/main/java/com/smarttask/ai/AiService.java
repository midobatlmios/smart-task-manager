package com.smarttask.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarttask.task.Task;
import com.smarttask.task.TaskRepository;
import com.smarttask.user.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AiService — Intégration de l'API Google Gemini (Alternative Gratuite)
 *
 * Ce service est le cœur de la fonctionnalité IA du projet PFE.
 * Il orchestre le flux complet :
 *
 *   1. buildPrompt()         → Formate les tâches en texte structuré pour Gemini
 *   2. callGeminiApi()       → Envoie le prompt via HTTP POST à Google Gemini
 *   3. parseResponse()       → Parse le JSON imbriqué retourné par Gemini
 *   4. applyAiAnalysis()     → Sauvegarde les scores en base MySQL
 *
 * Modèle utilisé : gemini-1.5-flash
 * Documentation API : https://ai.google.dev/gemini-api/docs
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiService {

    // ── Dépendances injectées ─────────────────────────────────
    private final TaskRepository  taskRepository;
    private final ObjectMapper    objectMapper;
    private final RestTemplate    restTemplate;

    // ── Configuration depuis application.properties ───────────
    @Value("${app.gemini.api-key}")
    private String apiKey;

    @Value("${app.gemini.model}")
    private String model;

    @Value("${app.gemini.api-url}")
    private String apiUrl;

    // ── Constantes ────────────────────────────────────────────
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // ═══════════════════════════════════════════════════════════
    // MÉTHODE PRINCIPALE — analyzeTasks()
    // ═══════════════════════════════════════════════════════════
    @Transactional
    public AiSuggestion.AnalysisResponse analyzeTasks(User user) {

        // 1. Récupérer les tâches actives (TODO + IN_PROGRESS) de l'utilisateur
        List<Task> activeTasks = taskRepository.findActiveTasksForAiAnalysis(user);

        if (activeTasks.isEmpty()) {
            log.info("Aucune tâche active pour l'analyse IA — user: {}", user.getEmail());
            throw new AiServiceException(
                    "Aucune tâche active à analyser. " +
                            "Créez des tâches en statut 'À faire' ou 'En cours' d'abord."
            );
        }

        log.info("Analyse IA démarrée — {} tâches — user: {}", activeTasks.size(), user.getEmail());

        // 2. Construire le prompt pour Gemini
        String prompt = buildPrompt(activeTasks);

        // 3. Appeler l'API Google Gemini
        String rawResponse = callGeminiApi(prompt);

        // 4. Parser la réponse JSON extraite de Gemini
        List<AiSuggestion.TaskSuggestion> suggestions = parseResponse(rawResponse, activeTasks);

        // 5. Sauvegarder les scores IA en base MySQL
        applyAiAnalysis(suggestions, activeTasks);

        // 6. Extraire le planning journalier du JSON
        String dailyPlan = extractDailyPlan(rawResponse, activeTasks);

        log.info("Analyse IA terminée — {} suggestions générées — user: {}", suggestions.size(), user.getEmail());

        return AiSuggestion.AnalysisResponse.builder()
                .suggestions(suggestions)
                .dailyPlan(dailyPlan)
                .analyzedCount(activeTasks.size())
                .build();
    }

    // ═══════════════════════════════════════════════════════════
    // ÉTAPE 1 — buildPrompt()
    // ═══════════════════════════════════════════════════════════
    String buildPrompt(List<Task> tasks) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("""
            Tu es un assistant de productivité expert. Analyse les tâches suivantes \
            et retourne UNIQUEMENT un objet JSON valide, sans backticks, \
            sans texte explicatif avant ou après le JSON. C'est critique pour mon application backend.
            
            Date du jour : %s
            
            Format de réponse OBLIGATOIRE (JSON strict) :
            {
              "suggestions": [
                {
                  "taskId": <id>,
                  "score": <1 à 10>,
                  "suggestion": "<explication courte en français, 1-2 sentences>",
                  "recommendedOrder": <position dans le planning du jour, 1 = premier>
                }
              ],
              "dailyPlan": "<conseil narratif global pour organiser la journée, 2-3 phrases>"
            }
            
            Règles de scoring :
            - 10 : tâche critique, en retard ou échéance aujourd'hui
            - 8-9 : haute priorité, échéance dans moins de 3 jours
            - 6-7 : priorité normale, échéance cette semaine
            - 3-5 : priorité moyenne, pas d'urgence immédiate
            - 1-2 : faible priorité, pas d'échéance proche
            
            Tâches à analyser :
            """.formatted(LocalDate.now().format(DATE_FMT)));

        for (int i = 0; i < tasks.size(); i++) {
            Task task = tasks.get(i);
            prompt.append("\n").append(i + 1).append(". ");
            prompt.append("ID=").append(task.getId());
            prompt.append(" | Titre: \"").append(task.getTitle()).append("\"");
            prompt.append(" | Priorité: ").append(task.getPriority());
            prompt.append(" | Statut: ").append(task.getStatus());

            if (task.getDueDate() != null) {
                prompt.append(" | Échéance: ").append(task.getDueDate().format(DATE_FMT));
                if (task.isOverdue()) {
                    long daysLate = LocalDate.now().toEpochDay() - task.getDueDate().toEpochDay();
                    prompt.append(" [EN RETARD DE ").append(daysLate).append(" JOUR(S)]");
                }
            } else {
                prompt.append(" | Échéance: non définie");
            }

            if (task.getDescription() != null && !task.getDescription().isBlank()) {
                String shortDesc = task.getDescription().length() > 80
                        ? task.getDescription().substring(0, 80) + "..."
                        : task.getDescription();
                prompt.append(" | Note: \"").append(shortDesc).append("\"");
            }
        }

        return prompt.toString();
    }

    // ═══════════════════════════════════════════════════════════
    // ÉTAPE 2 — callGeminiApi() (Adapté pour Google API v1beta)
    // ═══════════════════════════════════════════════════════════
    String callGeminiApi(String prompt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> textPart = Map.of("text", prompt);
        Map<String, Object> partsContainer = Map.of("parts", List.of(textPart));
        Map<String, Object> requestBody = Map.of("contents", List.of(partsContainer));

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        String cleanUrl = apiUrl.trim();
        if (cleanUrl.endsWith("/")) {
            cleanUrl = cleanUrl.substring(0, cleanUrl.length() - 1);
        }

        // URL Cible : https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=AQ...
        String fullUrl = cleanUrl + "/models/" + model.trim() + ":generateContent?key=" + apiKey.trim();

        try {
            log.debug("Appel API Gemini (Modèle : {})", model);
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.POST, entity, String.class);
            return extractTextFromGeminiResponse(response.getBody());

        } catch (HttpClientErrorException e) {
            log.error("Erreur API Gemini [{}]: {}", e.getStatusCode(), e.getResponseBodyAsString());
            // Lever l'exception pour voir le message réel si besoin
            throw new AiServiceException("Erreur de l'API Google : " + e.getResponseBodyAsString());
        } catch (Exception e) {
            log.error("Erreur réseau : {}", e.getMessage());
            throw new AiServiceException("Impossible de joindre l'IA.");
        }
    }

    /**
     * Extrait le texte utilisateur de la structure de réponse de Google Gemini :
     * candidates[0].content.parts[0].text
     */
    private String extractTextFromGeminiResponse(String apiResponseBody) {
        try {
            JsonNode root = objectMapper.readTree(apiResponseBody);
            JsonNode candidates = root.path("candidates");

            if (candidates.isArray() && candidates.size() > 0) {
                JsonNode parts = candidates.get(0).path("content").path("parts");
                if (parts.isArray() && parts.size() > 0) {
                    return parts.get(0).path("text").asText();
                }
            }
            throw new AiServiceException("Le format JSON de la réponse de Google Gemini est invalide.");
        } catch (JsonProcessingException e) {
            throw new AiServiceException("Impossible de décoder le flux JSON de Gemini : " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════
    // ÉTAPE 3 — parseResponse()
    // ═══════════════════════════════════════════════════════════
    List<AiSuggestion.TaskSuggestion> parseResponse(String rawResponse, List<Task> tasks) {
        try {
            String cleanJson = cleanJsonResponse(rawResponse);

            JsonNode root = objectMapper.readTree(cleanJson);
            JsonNode suggestionsNode = root.path("suggestions");

            if (!suggestionsNode.isArray()) {
                throw new AiServiceException("Le JSON retourné ne contient pas la liste 'suggestions'.");
            }

            Map<Long, Task> taskById = tasks.stream()
                    .collect(Collectors.toMap(Task::getId, t -> t));

            List<AiSuggestion.TaskSuggestion> suggestions = new ArrayList<>();

            for (JsonNode node : suggestionsNode) {
                long taskId = node.path("taskId").asLong();

                if (!taskById.containsKey(taskId)) {
                    log.warn("Gemini a retourné un taskId inconnu : {} — ignoré", taskId);
                    continue;
                }

                int score = node.path("score").asInt(5);
                score = Math.max(1, Math.min(10, score));

                String suggestion = node.path("suggestion").asText("Analyse indisponible.");
                int order = node.path("recommendedOrder").asInt(0);

                suggestions.add(AiSuggestion.TaskSuggestion.builder()
                        .taskId(taskId)
                        .score(score)
                        .suggestion(suggestion)
                        .recommendedOrder(order)
                        .build());
            }

            // Fallback pour les tâches oubliées par le modèle
            Set<Long> coveredIds = suggestions.stream()
                    .map(AiSuggestion.TaskSuggestion::getTaskId)
                    .collect(Collectors.toSet());

            for (Task task : tasks) {
                if (!coveredIds.contains(task.getId())) {
                    suggestions.add(AiSuggestion.TaskSuggestion.builder()
                            .taskId(task.getId())
                            .score(5)
                            .suggestion("Analyse automatique (Tâche omise par l'IA).")
                            .recommendedOrder(suggestions.size() + 1)
                            .build());
                }
            }

            return suggestions;

        } catch (JsonProcessingException e) {
            log.error("Erreur lors du parsing JSON de la réponse : {}", e.getMessage());
            return buildDefaultSuggestions(tasks); // Retourne des scores calculés par le serveur en cas de bug JSON
        }
    }

    private String cleanJsonResponse(String raw) {
        String cleaned = raw.trim();

        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceAll("^```(?:json)?\\s*", "");
            cleaned = cleaned.replaceAll("\\s*```$", "");
            cleaned = cleaned.trim();
        }

        int jsonStart = cleaned.indexOf('{');
        int jsonEnd   = cleaned.lastIndexOf('}');
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            cleaned = cleaned.substring(jsonStart, jsonEnd + 1);
        }

        return cleaned;
    }

    // ═══════════════════════════════════════════════════════════
    // ÉTAPE 4 — applyAiAnalysis()
    // ═══════════════════════════════════════════════════════════
    @Transactional
    public void applyAiAnalysis(List<AiSuggestion.TaskSuggestion> suggestions, List<Task> tasks) {
        Map<Long, Task> taskById = tasks.stream()
                .collect(Collectors.toMap(Task::getId, t -> t));

        int savedCount = 0;

        for (AiSuggestion.TaskSuggestion suggestion : suggestions) {
            Task task = taskById.get(suggestion.getTaskId());
            if (task == null) continue;

            task.applyAiAnalysis(suggestion.getScore(), suggestion.getSuggestion());
            taskRepository.save(task);
            savedCount++;
        }

        log.info("Base de données MySQL mise à jour avec succès : {}/{} tâches synchronisées.", savedCount, tasks.size());
    }

    // ── HELPERS ───────────────────────────────────────────────
    private String extractDailyPlan(String rawResponse, List<Task> tasks) {
        try {
            String cleanJson = cleanJsonResponse(rawResponse);
            JsonNode root = objectMapper.readTree(cleanJson);
            String plan = root.path("dailyPlan").asText("");

            if (!plan.isBlank()) return plan;
        } catch (Exception e) {
            log.debug("Impossible de lire la clé dailyPlan : {}", e.getMessage());
        }

        return "Organisez votre journée en commençant en priorité par les tâches affichant un score supérieur ou égal à 8.";
    }

    private List<AiSuggestion.TaskSuggestion> buildDefaultSuggestions(List<Task> tasks) {
        List<AiSuggestion.TaskSuggestion> defaults = new ArrayList<>();
        for (int i = 0; i < tasks.size(); i++) {
            Task task = tasks.get(i);
            int defaultScore = switch (task.getPriority()) {
                case URGENT -> 8;
                case HIGH   -> 6;
                case MEDIUM -> 4;
                case LOW    -> 2;
            };
            if (task.isOverdue()) defaultScore = Math.min(10, defaultScore + 2);

            defaults.add(AiSuggestion.TaskSuggestion.builder()
                    .taskId(task.getId())
                    .score(defaultScore)
                    .suggestion("Analyse IA indisponible. Score de secours estimé par l'application.")
                    .recommendedOrder(i + 1)
                    .build());
        }
        return defaults;
    }
}