// src/app/tasks/kanban/kanban.component.ts

import { ChangeDetectorRef, Component, OnInit, Inject, PLATFORM_ID }  from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule, isPlatformBrowser }        from '@angular/common';
import { FormsModule }         from '@angular/forms';
import { MatButtonModule }     from '@angular/material/button';
import { MatIconModule }       from '@angular/material/icon';
import { MatTooltipModule }    from '@angular/material/tooltip';
import { MatMenuModule }       from '@angular/material/menu';
import { MatChipsModule }      from '@angular/material/chips';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDialog }           from '@angular/material/dialog';
import { MatDialogModule }     from '@angular/material/dialog';
import { MatInputModule }      from '@angular/material/input';
import { MatFormFieldModule }  from '@angular/material/form-field';
import {
  CdkDragDrop, DragDropModule,
  moveItemInArray, transferArrayItem
} from '@angular/cdk/drag-drop';

import { TaskService }         from '../../core/services/task.service';
import { NotificationService } from '../../core/services/notification.service';
import { TaskModalComponent, TaskModalData } from '../task-modal/task-modal.component';
import { Task, TaskStatus, Priority } from '../../shared/models/task.model';

/**
 * KanbanComponent — Tableau Kanban avec drag-and-drop
 *
 * Trois colonnes : À faire / En cours / Terminé
 * Drag-and-drop : déplacer une carte → PATCH /tasks/{id}/status
 * Bouton "Nouvelle tâche" → ouvre TaskModal
 * Bouton "Analyser avec l'IA" → Sprint 5
 */

@Component({
  selector:    'app-kanban',
  templateUrl: './kanban.component.html',
  styleUrls:   ['./kanban.component.scss'],
  standalone:  true,
  imports: [
    CommonModule,
    FormsModule,
    DragDropModule,
    MatButtonModule,
    MatIconModule,
    MatTooltipModule,
    MatMenuModule,
    MatChipsModule,
    MatProgressSpinnerModule,
    MatDialogModule,
    MatInputModule,
    MatFormFieldModule,
  ]
})
export class KanbanComponent implements OnInit {
taskStatus = TaskStatus;
  // Tâches par colonne
  
  todoTasks:       Task[] = [];
  inProgressTasks: Task[] = [];
  doneTasks:       Task[] = [];

  isLoading = true;
  searchQuery = '';

  // Colonnes du Kanban
  columns = [
    { id: 'todo',       status: TaskStatus.TODO,        label: 'À faire',   color: '#6B7280', dotColor: '#6B7280' },
    { id: 'inProgress', status: TaskStatus.IN_PROGRESS, label: 'En cours',  color: '#2563EB', dotColor: '#2563EB' },
    { id: 'done',       status: TaskStatus.DONE,        label: 'Terminé',   color: '#15803D', dotColor: '#15803D' },
  ];

  isBrowser: boolean;

  constructor(
    private taskService:  TaskService,
    private notification: NotificationService,
    private dialog:       MatDialog,
    private cdr:          ChangeDetectorRef,
    private router:       Router,
    @Inject(PLATFORM_ID) private platformId: object
  ) {
    this.isBrowser = isPlatformBrowser(this.platformId);
  }

  ngOnInit(): void {
    if (this.isBrowser) {
      this.loadTasks();
    }
  }

  // ── Chargement ─────────────────────────────────────────────

  loadTasks(): void {
    this.isLoading = true;
    this.taskService.getAllTasks().subscribe({
      next: (tasks) => {
        this.distributeTasks(tasks);
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.notification.error('Impossible de charger les tâches');
        this.isLoading = false;
        this.cdr.detectChanges();
      }
    });
  }

  /** Distribue les tâches dans les 3 colonnes */
  private distributeTasks(tasks: Task[]): void {
    this.todoTasks       = tasks.filter(t => t.status === TaskStatus.TODO);
    this.inProgressTasks = tasks.filter(t => t.status === TaskStatus.IN_PROGRESS);
    this.doneTasks       = tasks.filter(t => t.status === TaskStatus.DONE);
  }

  /** Retourne le tableau de tâches d'une colonne */
  getTasksForColumn(status: TaskStatus): Task[] {
    switch (status) {
      case TaskStatus.TODO:        return this.todoTasks;
      case TaskStatus.IN_PROGRESS: return this.inProgressTasks;
      case TaskStatus.DONE:        return this.doneTasks;
      default: return [];
    }
  }

  // ── Drag and Drop ──────────────────────────────────────────

  /**
   * Déclenché quand une carte est déposée dans une colonne.
   * Met à jour l'UI immédiatement, puis appelle le backend.
   */
  onDrop(event: CdkDragDrop<Task[]>, targetStatus: TaskStatus): void {
    if (event.previousContainer === event.container) {
      // Déplacement dans la même colonne (réordonner)
      moveItemInArray(
        event.container.data,
        event.previousIndex,
        event.currentIndex
      );
    } else {
      // Déplacement vers une autre colonne
      const task = event.previousContainer.data[event.previousIndex];

      // 1. Mettre à jour l'UI immédiatement (optimistic update)
      transferArrayItem(
        event.previousContainer.data,
        event.container.data,
        event.previousIndex,
        event.currentIndex
      );

      // 2. Appeler le backend pour persister le changement
      this.taskService.updateStatus(task.id, targetStatus).subscribe({
        next: (updated) => {
          // Mettre à jour la tâche dans le tableau avec les données fraîches
          const idx = event.container.data.findIndex(t => t.id === updated.id);
          if (idx !== -1) event.container.data[idx] = updated;
        },
        error: () => {
          // Si erreur → annuler le déplacement dans l'UI
          transferArrayItem(
            event.container.data,
            event.previousContainer.data,
            event.currentIndex,
            event.previousIndex
          );
          this.notification.error('Impossible de mettre à jour le statut');
        }
      });
    }
  }

  // ── Création / Édition ─────────────────────────────────────

  openCreateModal(): void {
    const dialogRef = this.dialog.open(TaskModalComponent, {
      width: '520px',
      data:  {} as TaskModalData,
      disableClose: false,
    });

    dialogRef.afterClosed().subscribe(newTask => {
      if (newTask) {
        // Ajouter la nouvelle tâche dans la bonne colonne
        this.getTasksForColumn(newTask.status).push(newTask);
        this.notification.success('Tâche créée avec succès !');
        this.loadTasks();
      }
    });
  }

  openEditModal(task: Task): void {
    const dialogRef = this.dialog.open(TaskModalComponent, {
      width: '520px',
      data:  { task } as TaskModalData,
    });

    dialogRef.afterClosed().subscribe(updatedTask => {
      if (updatedTask) {
        this.loadTasks(); // Recharger pour simplifier
      }
    });
  }

  // ── Suppression ────────────────────────────────────────────

  deleteTask(task: Task, event: Event): void {
    event.stopPropagation(); // Empêcher d'ouvrir le modal d'édition

    if (!confirm(`Supprimer "${task.title}" ?`)) return;

    this.taskService.deleteTask(task.id).subscribe({
      next: () => {
        // Retirer la tâche de sa colonne
        this.todoTasks       = this.todoTasks.filter(t => t.id !== task.id);
        this.inProgressTasks = this.inProgressTasks.filter(t => t.id !== task.id);
        this.doneTasks       = this.doneTasks.filter(t => t.id !== task.id);
        this.notification.success('Tâche supprimée');
        this.loadTasks();
      },
      error: () => this.notification.error('Impossible de supprimer la tâche')
    });
  }

  // ── Helpers ────────────────────────────────────────────────

  /** Retourne la classe CSS du badge priorité */
  getPriorityClass(priority: Priority): string {
    return `badge-priority ${priority}`;
  }

  /** Retourne le label français de la priorité */
  getPriorityLabel(priority: Priority): string {
    const labels: Record<string, string> = {
      LOW: 'Faible', MEDIUM: 'Moyen', HIGH: 'Élevé', URGENT: 'Urgent'
    };
    return labels[priority] || priority;
  }

  /** Retourne la classe CSS du score IA */
  getAiScoreClass(score: number): string {
    if (score >= 8) return 'ai-score score-high';
    if (score >= 5) return 'ai-score score-medium';
    return 'ai-score score-low';
  }

  /** Formate la date d'échéance de façon lisible */
  formatDueDate(dueDate: string): string {
    const date  = new Date(dueDate);
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const diff = Math.floor((date.getTime() - today.getTime()) / 86400000);

    if (diff < 0)  return `J${diff}`;
    if (diff === 0) return 'Aujourd\'hui';
    if (diff === 1) return 'Demain';
    return date.toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' });
  }

  /** Nombre total de tâches */
  get totalTasks(): number {
    return this.todoTasks.length + this.inProgressTasks.length + this.doneTasks.length;
  }

  // ── IA ───────────────────────────────────────────────────────

  /** Redirige vers le panneau d'analyse IA */
  analyzeWithAi(): void {
    this.router.navigate(['/ai']);
  }
}
