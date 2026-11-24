// src/app/tasks/task-modal/task-modal.component.ts

import { ChangeDetectorRef, Component, Inject, OnInit } from '@angular/core';
import { CommonModule }  from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { MatDialogRef, MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule }     from '@angular/material/input';
import { MatButtonModule }    from '@angular/material/button';
import { MatSelectModule }    from '@angular/material/select';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatNativeDateModule } from '@angular/material/core';
import { MatChipsModule }     from '@angular/material/chips';
import { MatIconModule }      from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { COMMA, ENTER }       from '@angular/cdk/keycodes';
import { MatChipInputEvent }  from '@angular/material/chips';

import { TaskService }        from '../../core/services/task.service';
import { NotificationService } from '../../core/services/notification.service';
import { Task, TaskStatus, Priority } from '../../shared/models/task.model';

export interface TaskModalData {
  task?: Task;  // Si fourni = mode édition, sinon = mode création
}

/**
 * TaskModalComponent — Modal de création et d'édition des tâches
 *
 * Mode création : ouvert depuis le bouton "Nouvelle tâche"
 * Mode édition  : ouvert depuis le clic sur une carte Kanban
 */
@Component({
  selector:    'app-task-modal',
  templateUrl: './task-modal.component.html',
  styleUrls:   ['./task-modal.component.scss'],
  standalone:  true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatSelectModule,
    MatDatepickerModule,
    MatNativeDateModule,
    MatChipsModule,
    MatIconModule,
    MatProgressSpinnerModule,
  ]
})
export class TaskModalComponent implements OnInit {

  taskForm!:    FormGroup;
  isLoading   = false;
  isEditMode  = false;
  tags:        string[] = [];

  // Pour le chips input
  readonly separatorKeysCodes = [ENTER, COMMA] as const;

  // Options pour les selects
  priorities  = Object.values(Priority);
  statuses    = Object.values(TaskStatus);

  statusLabels: Record<string, string> = {
    TODO:        'À faire',
    IN_PROGRESS: 'En cours',
    DONE:        'Terminé'
  };

  priorityLabels: Record<string, string> = {
    LOW:    'Faible',
    MEDIUM: 'Moyen',
    HIGH:   'Élevé',
    URGENT: 'Urgent'
  };

  constructor(
    private fb:           FormBuilder,
    private taskService:  TaskService,
    private notification: NotificationService,
    private cdr:          ChangeDetectorRef,
    public  dialogRef:    MatDialogRef<TaskModalComponent>,
    @Inject(MAT_DIALOG_DATA) public data: TaskModalData
  ) {}

  ngOnInit(): void {
    this.isEditMode = !!this.data?.task;

    // Pré-remplir si mode édition
    const task = this.data?.task;
    if (task?.tags) this.tags = [...task.tags];

    this.taskForm = this.fb.group({
      title: [task?.title || '', [
        Validators.required,
        Validators.maxLength(255)
      ]],
      description: [task?.description || ''],
      status:      [task?.status   || TaskStatus.TODO],
      priority:    [task?.priority || Priority.MEDIUM],
      dueDate:     [task?.dueDate ? new Date(task.dueDate) : null],
    });
  }

  // ── Tags chips ────────────────────────────────────────────

  addTag(event: MatChipInputEvent): void {
    const value = (event.value || '').trim().toLowerCase();
    if (value && !this.tags.includes(value) && this.tags.length < 10) {
      this.tags.push(value);
    }
    event.chipInput!.clear();
  }

  removeTag(tag: string): void {
    this.tags = this.tags.filter(t => t !== tag);
  }

  // ── Soumission ────────────────────────────────────────────

  onSubmit(): void {
    if (this.taskForm.invalid) {
      this.taskForm.markAllAsTouched();
      return;
    }

    this.isLoading = true;

    const formValue = this.taskForm.value;
    const request = {
      title:       formValue.title.trim(),
      description: formValue.description || null,
      status:      formValue.status,
      priority:    formValue.priority,
      dueDate: formValue.dueDate
  ? this.formatDate(formValue.dueDate)
  : undefined,
      tags: this.tags
    };

    const call$ = this.isEditMode
      ? this.taskService.updateTask(this.data.task!.id, request)
      : this.taskService.createTask(request);

    call$.subscribe({
      next: (task) => {
        const msg = this.isEditMode ? 'Tâche modifiée' : 'Tâche créée';
        this.notification.success(msg);
        this.dialogRef.close(task); // retourner la tâche au Kanban
      },
      error: () => {
        this.isLoading = false;
        this.notification.error('Une erreur s\'est produite');
        this.cdr.markForCheck(); // app zoneless : rafraîchir la vue
      }
    });
  }

  onCancel(): void {
    this.dialogRef.close();
  }

  private formatDate(date: Date): string {
    return date.toISOString().split('T')[0]; // "2025-06-15"
  }
}
