package com.smarttask.task;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarttask.common.PagedResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.userdetails.UserDetailsService;
import com.smarttask.auth.JwtService;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests d'intégration — TaskController
 * Vérifie que les endpoints HTTP répondent correctement
 * sans démarrer le serveur complet (WebMvcTest).
 */
@WebMvcTest(TaskController.class)
@DisplayName("TaskController — Tests d'intégration")
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // Dépendances de JwtAuthFilter (chargé par @WebMvcTest)
    @MockBean private JwtService jwtService;
    @MockBean private UserDetailsService userDetailsService;

    @MockBean
    private TaskService taskService;

    private TaskDTO.Response sampleResponse;
    private TaskDTO.Request  sampleRequest;

    @BeforeEach
    void setUp() {
        sampleResponse = TaskDTO.Response.builder()
            .id(1L)
            .title("Configurer Spring Boot")
            .status(TaskStatus.TODO)
            .priority(Priority.HIGH)
            .dueDate(LocalDate.now().plusDays(3))
            .tags(Set.of("backend", "pfe"))
            .overdue(false)
            .build();

        sampleRequest = TaskDTO.Request.builder()
            .title("Configurer Spring Boot")
            .priority(Priority.HIGH)
            .dueDate(LocalDate.now().plusDays(3))
            .tags(Set.of("backend", "pfe"))
            .build();
    }

    // ── GET /api/tasks ────────────────────────────────────────

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("GET /api/tasks → retourne liste paginée 200")
    void getTasks_returns200() throws Exception {
        PagedResponse<TaskDTO.Response> paged = PagedResponse.<TaskDTO.Response>builder()
            .content(List.of(sampleResponse))
            .page(0).size(10).totalElements(1).totalPages(1)
            .first(true).last(true)
            .build();

        when(taskService.getFilteredTasks(any())).thenReturn(paged);

        mockMvc.perform(get("/api/tasks")
                .param("status", "TODO")
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].title").value("Configurer Spring Boot"));
    }

    // ── GET /api/tasks/{id} ───────────────────────────────────

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("GET /api/tasks/1 → retourne la tâche 200")
    void getTaskById_returns200() throws Exception {
        when(taskService.getTaskById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/tasks/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.title").value("Configurer Spring Boot"))
            .andExpect(jsonPath("$.status").value("TODO"));
    }

    // ── POST /api/tasks ───────────────────────────────────────

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("POST /api/tasks → crée une tâche 201")
    void createTask_returns201() throws Exception {
        when(taskService.createTask(any())).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/tasks")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(sampleRequest)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.title").value("Configurer Spring Boot"));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("POST /api/tasks → 400 si titre manquant")
    void createTask_titleRequired() throws Exception {
        TaskDTO.Request badRequest = TaskDTO.Request.builder().build(); // titre absent

        mockMvc.perform(post("/api/tasks")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(badRequest)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    // ── PUT /api/tasks/{id} ───────────────────────────────────

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("PUT /api/tasks/1 → met à jour 200")
    void updateTask_returns200() throws Exception {
        when(taskService.updateTask(eq(1L), any())).thenReturn(sampleResponse);

        mockMvc.perform(put("/api/tasks/1")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(sampleRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1));
    }

    // ── PATCH /api/tasks/{id}/status ──────────────────────────

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("PATCH /api/tasks/1/status → change le statut 200")
    void updateStatus_returns200() throws Exception {
        TaskDTO.Response inProgress = TaskDTO.Response.builder()
            .id(1L).title("Configurer Spring Boot")
            .status(TaskStatus.IN_PROGRESS).build();

        when(taskService.updateStatus(1L, TaskStatus.IN_PROGRESS)).thenReturn(inProgress);

        mockMvc.perform(patch("/api/tasks/1/status")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"IN_PROGRESS\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    // ── DELETE /api/tasks/{id} ────────────────────────────────

    @Test
    @WithMockUser(username = "test@example.com")
    @DisplayName("DELETE /api/tasks/1 → supprime 204")
    void deleteTask_returns204() throws Exception {
        doNothing().when(taskService).deleteTask(1L);

        mockMvc.perform(delete("/api/tasks/1").with(csrf()))
            .andExpect(status().isNoContent());

        verify(taskService).deleteTask(1L);
    }

    // ── Sans authentification ─────────────────────────────────

    @Test
    @DisplayName("GET /api/tasks sans JWT → 401 Unauthorized")
    void getTasks_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/tasks"))
            .andExpect(status().isUnauthorized());
    }
}
