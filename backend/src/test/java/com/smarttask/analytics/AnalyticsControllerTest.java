package com.smarttask.analytics;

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

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AnalyticsController.class)
@DisplayName("AnalyticsController — Tests d'intégration")
class AnalyticsControllerTest {

    @Autowired  private MockMvc         mockMvc;
    // Dépendances de JwtAuthFilter (chargé par @WebMvcTest)
    @MockBean private JwtService jwtService;
    @MockBean private UserDetailsService userDetailsService;

    @MockBean   private AnalyticsService analyticsService;

    private AnalyticsDTO fakeStats;

    @BeforeEach
    void setUp() {
        fakeStats = AnalyticsDTO.builder()
            .totalTasks(12).todoCount(4).inProgressCount(3)
            .doneCount(5).overdueCount(2).completionRate(42)
            .averageAiScore(6.8)
            .statusDistribution(List.of(4L, 3L, 5L))
            .lowCount(2).mediumCount(4).highCount(4).urgentCount(2)
            .weeklyCreated(List.of(3L, 5L, 2L, 7L))
            .weeklyCompleted(List.of(2L, 4L, 1L, 5L))
            .weeklyLabels(List.of("S1", "S2", "S3", "S4"))
            .overdueTasks(List.of(
                AnalyticsDTO.OverdueTaskItem.builder()
                    .id(1L).title("Rapport PFE")
                    .priority("HIGH").dueDate("15/05/2025").daysLate(3)
                    .build()
            ))
            .build();
    }

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("GET /api/analytics/summary → 200 avec toutes les stats")
    void getSummary_returns200() throws Exception {
        when(analyticsService.getSummary()).thenReturn(fakeStats);

        mockMvc.perform(get("/api/analytics/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalTasks").value(12))
            .andExpect(jsonPath("$.completionRate").value(42))
            .andExpect(jsonPath("$.overdueCount").value(2))
            .andExpect(jsonPath("$.averageAiScore").value(6.8))
            .andExpect(jsonPath("$.statusDistribution").isArray())
            .andExpect(jsonPath("$.statusDistribution[0]").value(4))
            .andExpect(jsonPath("$.weeklyLabels[0]").value("S1"))
            .andExpect(jsonPath("$.overdueTasks[0].title").value("Rapport PFE"))
            .andExpect(jsonPath("$.overdueTasks[0].daysLate").value(3));
    }

    @Test
    @DisplayName("GET /api/analytics/summary sans JWT → 401")
    void getSummary_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/analytics/summary"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("GET /api/analytics/summary → champs priorité présents")
    void getSummary_containsPriorityFields() throws Exception {
        when(analyticsService.getSummary()).thenReturn(fakeStats);

        mockMvc.perform(get("/api/analytics/summary"))
            .andExpect(jsonPath("$.lowCount").value(2))
            .andExpect(jsonPath("$.mediumCount").value(4))
            .andExpect(jsonPath("$.highCount").value(4))
            .andExpect(jsonPath("$.urgentCount").value(2));
    }
}
