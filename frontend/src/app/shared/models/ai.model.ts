// ═══════════════════════════════════════════════════
// src/app/shared/models/ai.model.ts
// Correspond aux DTOs AiSuggestion Spring Boot
// ═══════════════════════════════════════════════════

export interface TaskSuggestion {
  taskId:           number;
  score:            number;   // 1-10
  suggestion:       string;
  recommendedOrder: number;
}

export interface AiAnalysisResponse {
  suggestions:   TaskSuggestion[];
  dailyPlan:     string;
  analyzedCount: number;
}

// ═══════════════════════════════════════════════════
// src/app/shared/models/analytics.model.ts
// Correspond à AnalyticsDTO Spring Boot
// ═══════════════════════════════════════════════════

export interface OverdueTaskItem {
  id:       number;
  title:    string;
  priority: string;
  dueDate:  string;
  daysLate: number;
}

export interface AnalyticsSummary {
  // KPIs
  totalTasks:      number;
  todoCount:       number;
  inProgressCount: number;
  doneCount:       number;
  overdueCount:    number;
  completionRate:  number;
  averageAiScore:  number;

  // Donut chart [todo, inProgress, done]
  statusDistribution: number[];

  // Bar chart
  lowCount:    number;
  mediumCount: number;
  highCount:   number;
  urgentCount: number;

  // Line chart (4 semaines)
  weeklyCreated:   number[];
  weeklyCompleted: number[];
  weeklyLabels:    string[];

  // Tableau retard
  overdueTasks: OverdueTaskItem[];
}
