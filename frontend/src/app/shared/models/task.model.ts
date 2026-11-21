// ═══════════════════════════════════════════════════
// src/app/shared/models/task.model.ts
// Interfaces TypeScript pour les tâches
// Doit correspondre exactement aux DTOs Spring Boot
// ═══════════════════════════════════════════════════

export enum TaskStatus {
  TODO        = 'TODO',
  IN_PROGRESS = 'IN_PROGRESS',
  DONE        = 'DONE'
}

export enum Priority {
  LOW    = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH   = 'HIGH',
  URGENT = 'URGENT'
}

// Correspond à TaskDTO.Response (Spring Boot)
export interface Task {
  id:               number;
  title:            string;
  description?:     string;
  status:           TaskStatus;
  priority:         Priority;
  dueDate?:         string;       // format ISO : "2025-06-15"
  tags:             string[];
  overdue:          boolean;

  // Champs IA (null avant la première analyse)
  aiPriorityScore?: number;       // 1-10
  aiSuggestion?:    string;
  aiAnalyzedAt?:    string;

  createdAt:        string;
  updatedAt:        string;
}

// Correspond à TaskDTO.Request (Spring Boot)
export interface TaskRequest {
  title:       string;
  description?: string;
  status?:     TaskStatus;
  priority?:   Priority;
  dueDate?:    string;
  tags?:       string[];
}

// Correspond à TaskDTO.StatusUpdate
export interface StatusUpdate {
  status: TaskStatus;
}

// Correspond à PagedResponse<TaskDTO.Response>
export interface PagedResponse<T> {
  content:       T[];
  page:          number;
  size:          number;
  totalElements: number;
  totalPages:    number;
  first:         boolean;
  last:          boolean;
}

// Correspond à TaskStatsDTO
export interface TaskStats {
  total:          number;
  todo:           number;
  inProgress:     number;
  done:           number;
  overdue:        number;
  completionRate: number;
}

// Paramètres de filtre pour GET /api/tasks
export interface TaskFilter {
  status?:      TaskStatus;
  priority?:    Priority;
  search?:      string;
  tag?:         string;
  overdueOnly?: boolean;
  page?:        number;
  size?:        number;
  sortBy?:      string;
  sortDir?:     string;
}
