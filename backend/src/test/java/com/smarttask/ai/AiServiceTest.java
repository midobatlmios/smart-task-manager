package com.smarttask.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarttask.task.*;
import com.smarttask.user.Role;
import com.smarttask.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires — AiService
 * Couvre : buildPrompt, callClaudeApi, parseResponse, applyAiAnalysis
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AiService — Tests unitaires")
class AiServiceTest {

    @Mock private RestTemplate   restTemplate;
    @Mock private TaskRepository taskRepository;
    @Spy  private ObjectMapper   objectMapper = new ObjectMapper();

    @InjectMocks
    private AiService aiService;

    private User  testUser;
    private Task  task1;
    private Task  task2;

    // Simule une vraie réponse de l'API Anthropic
    private static final String FAKE_ANTHROPIC_RESPONSE = """
        {
          "content": [
            {
              "type": "text",
              "text": "{\\"suggestions\\": [{\\"taskId\\": 1, \\"score\\": 9, \\"suggestion\\": \\"Tâche urgente en retard.\\", \\"recommendedOrder\\": 1}, {\\"taskId\\": 2, \\"score\\": 6, \\"suggestion\\": \\"Priorité normale.\\", \\"recommendedOrder\\": 2}], \\"dailyPlan\\": \\"Commencez par la tâche 1.\\"}"
            }
          ]
        }
        """;

    @BeforeEach
    void setUp() throws Exception {
        // Injecter les @Value manuellement (pas de Spring context dans les tests unitaires)
        setField(aiService, "apiKey",    "sk-ant-test-key");
        setField(aiService, "model",     "claude-sonnet-4-20250514");
        setField(aiService, "maxTokens", 1000);
        setField(aiService, "apiUrl",    "https://api.anthropic.com/v1/messages");

        testUser = User.builder()
            .id(1L).email("test@example.com")
            .fullName("Test User").role(Role.USER)
            .build();

        task1 = Task.builder()
            .id(1L).user(testUser).title("Finir rapport PFE")
            .status(TaskStatus.TODO).priority(Priority.HIGH)
            .dueDate(LocalDate.now().minusDays(1))  // en retard
            .tags(new HashSet<>()).build();

        task2 = Task.builder()
            .id(2L).user(testUser).title("Corriger bug login")
            .status(TaskStatus.IN_PROGRESS).priority(Priority.MEDIUM)
            .dueDate(LocalDate.now().plusDays(5))
            .tags(new HashSet<>()).build();
    }

    // ── Tests buildPrompt() ───────────────────────────────────

    @Test
    @DisplayName("buildPrompt() → contient les IDs et titres des tâches")
    void buildPrompt_containsTaskInfo() {
        String prompt = aiService.buildPrompt(List.of(task1, task2));

        assertThat(prompt).contains("ID=1");
        assertThat(prompt).contains("Finir rapport PFE");
        assertThat(prompt).contains("ID=2");
        assertThat(prompt).contains("Corriger bug login");
        assertThat(prompt).contains("HIGH");
        assertThat(prompt).contains("MEDIUM");
    }

    @Test
    @DisplayName("buildPrompt() → mentionne EN RETARD si dueDate dépassée")
    void buildPrompt_mentionsOverdue() {
        String prompt = aiService.buildPrompt(List.of(task1));
        assertThat(prompt).contains("EN RETARD");
    }

    @Test
    @DisplayName("buildPrompt() → contient la date du jour")
    void buildPrompt_containsToday() {
        String prompt = aiService.buildPrompt(List.of(task1));
        assertThat(prompt).contains("Date du jour");
    }

    // ── Tests callClaudeApi() ─────────────────────────────────

    @Test
    @DisplayName("callClaudeApi() → retourne le texte de la réponse Claude")
    void callClaudeApi_success() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(), eq(String.class)))
            .thenReturn(ResponseEntity.ok(FAKE_ANTHROPIC_RESPONSE));

        String result = aiService.callClaudeApi("Test prompt");

        // Vérifier que le texte extrait contient le JSON de suggestions
        assertThat(result).contains("suggestions");
        assertThat(result).contains("taskId");
    }

    @Test
    @DisplayName("callClaudeApi() → lève AiServiceException si clé API invalide (401)")
    void callClaudeApi_invalidKey() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(), eq(String.class)))
            .thenThrow(new HttpClientErrorException(HttpStatus.UNAUTHORIZED, "Unauthorized"));

        assertThatThrownBy(() -> aiService.callClaudeApi("prompt"))
            .isInstanceOf(AiServiceException.class)
            .hasMessageContaining("Clé API");
    }

    @Test
    @DisplayName("callClaudeApi() → lève AiServiceException si quota dépassé (429)")
    void callClaudeApi_quotaExceeded() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(), eq(String.class)))
            .thenThrow(new HttpClientErrorException(HttpStatus.TOO_MANY_REQUESTS, "Rate limit"));

        assertThatThrownBy(() -> aiService.callClaudeApi("prompt"))
            .isInstanceOf(AiServiceException.class)
            .hasMessageContaining("Quota");
    }

    // ── Tests parseResponse() ─────────────────────────────────

    @Test
    @DisplayName("parseResponse() → parse correctement le JSON de Claude")
    void parseResponse_success() {
        String claudeText = """
            {"suggestions": [
              {"taskId": 1, "score": 9, "suggestion": "Urgent.", "recommendedOrder": 1},
              {"taskId": 2, "score": 6, "suggestion": "Normal.", "recommendedOrder": 2}
            ], "dailyPlan": "Commencez par la tâche 1."}
            """;

        List<AiSuggestion.TaskSuggestion> suggestions =
            aiService.parseResponse(claudeText, List.of(task1, task2));

        assertThat(suggestions).hasSize(2);
        assertThat(suggestions.get(0).getTaskId()).isEqualTo(1L);
        assertThat(suggestions.get(0).getScore()).isEqualTo(9);
        assertThat(suggestions.get(0).getSuggestion()).isEqualTo("Urgent.");
        assertThat(suggestions.get(1).getScore()).isEqualTo(6);
    }

    @Test
    @DisplayName("parseResponse() → clamp le score entre 1 et 10")
    void parseResponse_clampScore() {
        String badJson = """
            {"suggestions": [
              {"taskId": 1, "score": 15, "suggestion": "Score trop élevé.", "recommendedOrder": 1}
            ], "dailyPlan": ""}
            """;

        List<AiSuggestion.TaskSuggestion> suggestions =
            aiService.parseResponse(badJson, List.of(task1, task2));

        // Score 15 doit être clampé à 10
        assertThat(suggestions.stream()
            .filter(s -> s.getTaskId() == 1L)
            .findFirst().get().getScore()).isEqualTo(10);
    }

    @Test
    @DisplayName("parseResponse() → gère les backticks dans la réponse Claude")
    void parseResponse_withBackticks() {
        String withBackticks = "```json\n" +
            "{\"suggestions\": [{\"taskId\": 1, \"score\": 7, \"suggestion\": \"Test.\", \"recommendedOrder\": 1}]," +
            "\"dailyPlan\": \"Plan.\"}\n```";

        List<AiSuggestion.TaskSuggestion> suggestions =
            aiService.parseResponse(withBackticks, List.of(task1, task2));

        assertThat(suggestions.stream()
            .filter(s -> s.getTaskId() == 1L)
            .findFirst()).isPresent();
    }

    @Test
    @DisplayName("parseResponse() → retourne suggestions par défaut si JSON invalide")
    void parseResponse_invalidJson_returnsDefaults() {
        List<AiSuggestion.TaskSuggestion> suggestions =
            aiService.parseResponse("CECI N'EST PAS DU JSON", List.of(task1, task2));

        // Ne pas planter — retourner des suggestions de base
        assertThat(suggestions).isNotEmpty();
        assertThat(suggestions).hasSize(2);
    }

    // ── Tests applyAiAnalysis() ───────────────────────────────

    @Test
    @DisplayName("applyAiAnalysis() → sauvegarde les scores en base")
    void applyAiAnalysis_savesScores() {
        List<AiSuggestion.TaskSuggestion> suggestions = List.of(
            AiSuggestion.TaskSuggestion.builder()
                .taskId(1L).score(9).suggestion("Urgent.").build(),
            AiSuggestion.TaskSuggestion.builder()
                .taskId(2L).score(6).suggestion("Normal.").build()
        );

        aiService.applyAiAnalysis(suggestions, List.of(task1, task2));

        // Vérifier que save() a été appelé 2 fois
        verify(taskRepository, times(2)).save(any(Task.class));

        // Vérifier que les scores ont été appliqués sur les entités
        assertThat(task1.getAiPriorityScore()).isEqualTo(9);
        assertThat(task1.getAiSuggestion()).isEqualTo("Urgent.");
        assertThat(task1.getAiAnalyzedAt()).isNotNull();

        assertThat(task2.getAiPriorityScore()).isEqualTo(6);
        assertThat(task2.getAiSuggestion()).isEqualTo("Normal.");
    }

    // ── Helpers ───────────────────────────────────────────────

    /** Injecte une valeur dans un champ privé (remplace @Value dans les tests) */
    private void setField(Object target, String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
