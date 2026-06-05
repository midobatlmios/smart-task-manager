package com.smarttask;

import com.smarttask.common.ResourceNotFoundException;
import com.smarttask.task.*;
import com.smarttask.user.Role;
import com.smarttask.user.User;
import com.smarttask.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires — TaskService (Sprint 2)
 * Couverture : getAllTasks, getTaskById, createTask, updateTask,
 *              deleteTask, updateStatus, getOverdueTasks
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TaskService — Tests unitaires")
@SuppressWarnings("SpellCheckingInspection")
class TaskServiceTest {

    @Mock private TaskRepository taskRepository;
    @Mock private TagRepository tagRepository;
    @Mock private UserRepository userRepository;
    @Mock private TaskMapper taskMapper;
    @Mock private SecurityContext securityContext;
    @Mock private Authentication  authentication;

    @InjectMocks
    private TaskService taskService;

    private User testUser;
    private Task testTask;
    private TaskDTO.Request createRequest;

    @BeforeEach
    void setUp() {
        // Mock de l'utilisateur connecté dans le SecurityContext
        when(authentication.getName()).thenReturn("test@example.com");
        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        // Utilisateur de test
        testUser = User.builder()
            .id(1L)
            .fullName("Test User")
            .email("test@example.com")
            .passwordHash("hashed")
            .role(Role.USER)
            .build();

        // Tâche de test
        testTask = Task.builder()
            .id(1L)
            .user(testUser)
            .title("Configurer Spring Boot")
            .description("Setup du projet PFE")
            .status(TaskStatus.TODO)
            .priority(Priority.HIGH)
            .dueDate(LocalDate.now().plusDays(3))
            .tags(new HashSet<>())
            .build();

        // Requête de création
        createRequest = TaskDTO.Request.builder()
            .title("Nouvelle tâche")
            .description("Description de la tâche")
            .status(TaskStatus.TODO)
            .priority(Priority.MEDIUM)
            .dueDate(LocalDate.now().plusDays(7))
            .tags(Set.of("pfe", "backend"))
            .build();

        // Mock userRepository pour getCurrentUser()
        when(userRepository.findByEmail("test@example.com"))
            .thenReturn(Optional.of(testUser));
    }

    // ── Tests READ ────────────────────────────────────────────

    @Test
    @DisplayName("getAllTasks() → retourne la liste des tâches de l'utilisateur")
    void getAllTasks_success() {
        when(taskRepository.findByUserOrderByCreatedAtDesc(testUser))
            .thenReturn(List.of(testTask));
        when(taskMapper.toResponse(testTask))
            .thenReturn(TaskDTO.Response.builder().id(1L).title("Configurer Spring Boot").build());

        List<TaskDTO.Response> result = taskService.getAllTasks();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Configurer Spring Boot");
        verify(taskRepository).findByUserOrderByCreatedAtDesc(testUser);
    }

    @Test
    @DisplayName("getTaskById() → retourne la tâche si elle appartient à l'user")
    void getTaskById_success() {
        when(taskRepository.findByIdAndUser(1L, testUser))
            .thenReturn(Optional.of(testTask));
        when(taskMapper.toResponse(testTask))
            .thenReturn(TaskDTO.Response.builder().id(1L).build());

        TaskDTO.Response result = taskService.getTaskById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("getTaskById() → lève ResourceNotFoundException si tâche inconnue")
    void getTaskById_notFound() {
        when(taskRepository.findByIdAndUser(99L, testUser))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTaskById(99L))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("99");
    }

    // ── Tests CREATE ──────────────────────────────────────────

    @Test
    @DisplayName("createTask() → crée une tâche avec tags")
    void createTask_success() {
        Tag tagPfe = Tag.builder().id(1L).name("pfe").user(testUser).build();
        Tag tagBe  = Tag.builder().id(2L).name("backend").user(testUser).build();

        when(tagRepository.findByNameAndUser("pfe", testUser))
            .thenReturn(Optional.of(tagPfe));
        when(tagRepository.findByNameAndUser("backend", testUser))
            .thenReturn(Optional.empty());
        when(tagRepository.save(any(Tag.class))).thenReturn(tagBe);
        when(taskRepository.save(any(Task.class))).thenReturn(testTask);
        when(taskMapper.toResponse(any(Task.class)))
            .thenReturn(TaskDTO.Response.builder().id(1L).title("Nouvelle tâche").build());

        TaskDTO.Response result = taskService.createTask(createRequest);

        assertThat(result).isNotNull();
        verify(taskRepository).save(any(Task.class));
    }

    @Test
    @DisplayName("createTask() → status par défaut = TODO si non fourni")
    void createTask_defaultStatus() {
        createRequest.setStatus(null);  // pas de statut dans la requête

        when(tagRepository.findByNameAndUser(anyString(), eq(testUser)))
            .thenReturn(Optional.empty());
        when(tagRepository.save(any(Tag.class))).thenAnswer(inv -> inv.getArgument(0));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            // Vérifier que le statut par défaut est TODO
            assertThat(t.getStatus()).isEqualTo(TaskStatus.TODO);
            return testTask;
        });
        when(taskMapper.toResponse(any())).thenReturn(new TaskDTO.Response());

        taskService.createTask(createRequest);
        verify(taskRepository).save(argThat(t -> t.getStatus() == TaskStatus.TODO));
    }

    // ── Tests UPDATE ──────────────────────────────────────────

    @Test
    @DisplayName("updateStatus() → change le statut Kanban")
    void updateStatus_success() {
        when(taskRepository.findByIdAndUser(1L, testUser))
            .thenReturn(Optional.of(testTask));
        when(taskRepository.save(testTask)).thenReturn(testTask);
        when(taskMapper.toResponse(testTask))
            .thenReturn(TaskDTO.Response.builder()
                .id(1L).status(TaskStatus.IN_PROGRESS).build());

        TaskDTO.Response result = taskService.updateStatus(1L, TaskStatus.IN_PROGRESS);

        assertThat(result.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        verify(taskRepository).save(testTask);
    }

    // ── Tests DELETE ──────────────────────────────────────────

    @Test
    @DisplayName("deleteTask() → supprime la tâche")
    void deleteTask_success() {
        when(taskRepository.findByIdAndUser(1L, testUser))
            .thenReturn(Optional.of(testTask));

        assertThatCode(() -> taskService.deleteTask(1L))
            .doesNotThrowAnyException();

        verify(taskRepository).delete(testTask);
    }

    @Test
    @DisplayName("deleteTask() → lève exception si tâche n'appartient pas à l'user")
    void deleteTask_notOwned() {
        when(taskRepository.findByIdAndUser(1L, testUser))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.deleteTask(1L))
            .isInstanceOf(ResourceNotFoundException.class);

        verify(taskRepository, never()).delete((Task) any());
    }

    // ── Tests OVERDUE ─────────────────────────────────────────

    @Test
    @DisplayName("getOverdueTasks() → retourne les tâches en retard")
    void getOverdueTasks_success() {
        Task overdueTask = Task.builder()
            .id(2L)
            .user(testUser)
            .title("Tâche en retard")
            .status(TaskStatus.TODO)
            .dueDate(LocalDate.now().minusDays(2))  // passé
            .tags(new HashSet<>())
            .build();

        when(taskRepository.findOverdueTasks(eq(testUser), any(LocalDate.class)))
            .thenReturn(List.of(overdueTask));
        when(taskMapper.toResponse(overdueTask))
            .thenReturn(TaskDTO.Response.builder().id(2L).overdue(true).build());

        List<TaskDTO.Response> result = taskService.getOverdueTasks();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).isOverdue()).isTrue();
    }

}
