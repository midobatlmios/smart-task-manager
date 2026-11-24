package com.smarttask.ai;

import com.smarttask.user.Role;
import com.smarttask.user.User;
import com.smarttask.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.userdetails.UserDetailsService;
import com.smarttask.auth.JwtService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AiController.class)
@DisplayName("AiController — Tests d'intégration")
class AiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Dépendances de JwtAuthFilter (chargé par @WebMvcTest)
    @MockBean private JwtService jwtService;
    @MockBean private UserDetailsService userDetailsService;

    @MockBean private AiService      aiService;
    @MockBean private UserRepository userRepository;

    private User testUser;
    private AiSuggestion.AnalysisResponse fakeResponse;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
            .id(1L).email("test@example.com")
            .fullName("Test User").role(Role.USER)
            .build();

        fakeResponse = AiSuggestion.AnalysisResponse.builder()
            .suggestions(List.of(
                AiSuggestion.TaskSuggestion.builder()
                    .taskId(1L).score(9)
                    .suggestion("Tâche urgente.").recommendedOrder(1)
                    .build()
            ))
            .dailyPlan("Commencez par la tâche 1.")
            .analyzedCount(1)
            .build();
    }

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("POST /api/ai/suggest → 200 OK avec suggestions")
    void suggest_returns200() throws Exception {
        when(userRepository.findByEmail("test@example.com"))
            .thenReturn(Optional.of(testUser));
        when(aiService.analyzeTasks(any(User.class)))
            .thenReturn(fakeResponse);

        mockMvc.perform(post("/api/ai/suggest").with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.analyzedCount").value(1))
            .andExpect(jsonPath("$.suggestions[0].score").value(9))
            .andExpect(jsonPath("$.dailyPlan").value("Commencez par la tâche 1."));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("POST /api/ai/suggest → 503 si API Claude indisponible")
    void suggest_returns503_whenAiFails() throws Exception {
        when(userRepository.findByEmail("test@example.com"))
            .thenReturn(Optional.of(testUser));
        when(aiService.analyzeTasks(any(User.class)))
            .thenThrow(new AiServiceException("Clé API invalide."));

        mockMvc.perform(post("/api/ai/suggest").with(csrf()))
            .andExpect(status().isServiceUnavailable());
    }

    @Test
    @DisplayName("POST /api/ai/suggest sans JWT → 401 Unauthorized")
    void suggest_withoutAuth_returns401() throws Exception {
        mockMvc.perform(post("/api/ai/suggest").with(csrf()))
            .andExpect(status().isUnauthorized());
    }
}
