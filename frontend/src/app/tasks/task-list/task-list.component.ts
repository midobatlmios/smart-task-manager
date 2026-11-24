// src/app/tasks/task-list/task-list.component.ts

import { ChangeDetectorRef, Component, OnInit, ViewChild, Inject, PLATFORM_ID } from '@angular/core';
import { CommonModule, isPlatformBrowser }    from '@angular/common';
import { FormsModule }     from '@angular/forms';
import { MatTableModule, MatTableDataSource } from '@angular/material/table';
import { MatPaginatorModule, MatPaginator } from '@angular/material/paginator';
import { MatSortModule, MatSort } from '@angular/material/sort';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule }    from '@angular/material/input';
import { MatSelectModule }   from '@angular/material/select';
import { MatButtonModule }   from '@angular/material/button';
import { MatIconModule }     from '@angular/material/icon';
import { MatTooltipModule }  from '@angular/material/tooltip';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { debounceTime, Subject }      from 'rxjs';

import { TaskService }         from '../../core/services/task.service';
import { NotificationService } from '../../core/services/notification.service';
import { TaskModalComponent, TaskModalData } from '../task-modal/task-modal.component';
import { Task, TaskStatus, Priority, TaskFilter } from '../../shared/models/task.model';

@Component({
  selector:    'app-task-list',
  templateUrl: './task-list.component.html',
  styleUrls:   ['./task-list.component.scss'],
  standalone:  true,
  imports: [
    CommonModule, FormsModule,
    MatTableModule, MatPaginatorModule, MatSortModule,
    MatFormFieldModule, MatInputModule, MatSelectModule,
    MatButtonModule, MatIconModule,
    MatTooltipModule, MatProgressSpinnerModule, MatDialogModule,
  ]
})
export class TaskListComponent implements OnInit {

  @ViewChild(MatPaginator) paginator!: MatPaginator;
  @ViewChild(MatSort)      sort!:      MatSort;

  displayedColumns = ['title', 'status', 'priority', 'dueDate', 'tags', 'aiScore', 'actions'];
  dataSource       = new MatTableDataSource<Task>([]);

  isLoading      = true;
  totalElements  = 0;

  searchQuery      = '';
  selectedStatus   = '';
  selectedPriority = '';
  private searchSubject = new Subject<string>();

  statuses = [
    { value: '',            label: 'Tous les statuts' },
    { value: 'TODO',        label: 'À faire'          },
    { value: 'IN_PROGRESS', label: 'En cours'         },
    { value: 'DONE',        label: 'Terminé'          },
  ];

  priorities = [
    { value: '',       label: 'Toutes priorités' },
    { value: 'LOW',    label: 'Faible'           },
    { value: 'MEDIUM', label: 'Moyen'            },
    { value: 'HIGH',   label: 'Élevé'            },
    { value: 'URGENT', label: 'Urgent'           },
  ];

  statusLabels:   Record<string, string> = {
    TODO: 'À faire', IN_PROGRESS: 'En cours', DONE: 'Terminé'
  };
  priorityLabels: Record<string, string> = {
    LOW: 'Faible', MEDIUM: 'Moyen', HIGH: 'Élevé', URGENT: 'Urgent'
  };

  isBrowser: boolean;

  constructor(
    private taskService:  TaskService,
    private notification: NotificationService,
    private dialog:       MatDialog,
    private cdr:          ChangeDetectorRef,
    @Inject(PLATFORM_ID) private platformId: object
  ) {
    this.isBrowser = isPlatformBrowser(this.platformId);
  }

  ngOnInit(): void {
    if (this.isBrowser) {
      this.loadTasks();
      this.searchSubject.pipe(debounceTime(400))
        .subscribe(() => this.loadTasks());
    }
  }

  loadTasks(): void {
    this.isLoading = true;
    const filter: TaskFilter = {
      search:   this.searchQuery      || undefined,
      status:   (this.selectedStatus   as TaskStatus) || undefined,
      priority: (this.selectedPriority as Priority)   || undefined,
      page: 0, size: 100, sortBy: 'createdAt', sortDir: 'desc'
    };

    this.taskService.getFilteredTasks(filter).subscribe({
      next: (page) => {
        this.dataSource.data = page.content;
        this.totalElements   = page.totalElements;
        this.isLoading       = false;
        // App zoneless : il faut signaler à Angular de rafraîchir la vue
        this.cdr.markForCheck();
        setTimeout(() => {
          this.dataSource.paginator = this.paginator;
          this.dataSource.sort      = this.sort;
        });
      },
      error: () => {
        this.notification.error('Impossible de charger les tâches');
        this.isLoading = false;
        this.cdr.markForCheck();
      }
    });
  }

  onSearchChange():  void { this.searchSubject.next(this.searchQuery); }
  onFilterChange():  void { this.loadTasks(); }

  clearFilters(): void {
    this.searchQuery = ''; this.selectedStatus = ''; this.selectedPriority = '';
    this.loadTasks();
  }

  get hasActiveFilters(): boolean {
    return !!(this.searchQuery || this.selectedStatus || this.selectedPriority);
  }

  openCreateModal(): void {
    this.dialog.open(TaskModalComponent, { width: '520px', data: {} as TaskModalData })
      .afterClosed().subscribe(() => this.loadTasks());
  }

  openEditModal(task: Task): void {
    this.dialog.open(TaskModalComponent, { width: '520px', data: { task } as TaskModalData })
      .afterClosed().subscribe(() => this.loadTasks());
  }

  deleteTask(task: Task, event: Event): void {
    event.stopPropagation();
    if (!confirm(`Supprimer "${task.title}" ?`)) return;
    this.taskService.deleteTask(task.id).subscribe({
      next:  () => { this.notification.success('Tâche supprimée'); this.loadTasks(); },
      error: () => this.notification.error('Impossible de supprimer')
    });
  }

  getPriorityClass(p: string): string { return `badge-priority ${p}`; }
  getStatusClass(s: string):   string { return `badge-status ${s}`; }

  getAiScoreClass(score: number): string {
    if (score >= 8) return 'ai-score score-high';
    if (score >= 5) return 'ai-score score-medium';
    return 'ai-score score-low';
  }

  formatDate(d: string): string {
    return new Date(d).toLocaleDateString('fr-FR', {
      day: '2-digit', month: 'short', year: 'numeric'
    });
  }
}
