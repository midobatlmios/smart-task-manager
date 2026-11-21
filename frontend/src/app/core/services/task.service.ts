// src/app/core/services/task.service.ts

import { Injectable }    from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable }    from 'rxjs';
import { environment }   from '../../../environments/environment';
import {
  Task, TaskRequest, StatusUpdate,
  PagedResponse, TaskStats, TaskFilter
} from '../../shared/models/task.model';

/**
 * TaskService — Tous les appels HTTP vers l'API Spring Boot
 *
 * Le JWT est ajouté automatiquement par JwtInterceptor.
 * Pas besoin de gérer les headers ici.
 */
@Injectable({ providedIn: 'root' })
export class TaskService {

  private readonly API = environment.apiUrl;

  constructor(private http: HttpClient) {}

  // ── READ ───────────────────────────────────────────────────

  /** GET /api/tasks/all — toutes les tâches (pour le Kanban) */
  getAllTasks(): Observable<Task[]> {
    return this.http.get<Task[]>(`${this.API}/tasks/all`);
  }

  /** GET /api/tasks — liste filtrée + paginée (pour la vue Liste) */
  getFilteredTasks(filter: TaskFilter): Observable<PagedResponse<Task>> {
    let params = new HttpParams();
    if (filter.status)      params = params.set('status',      filter.status);
    if (filter.priority)    params = params.set('priority',    filter.priority);
    if (filter.search)      params = params.set('search',      filter.search);
    if (filter.tag)         params = params.set('tag',         filter.tag);
    if (filter.overdueOnly) params = params.set('overdueOnly', 'true');
    if (filter.page  != null) params = params.set('page',   filter.page.toString());
    if (filter.size  != null) params = params.set('size',   filter.size.toString());
    if (filter.sortBy)       params = params.set('sortBy',  filter.sortBy);
    if (filter.sortDir)      params = params.set('sortDir', filter.sortDir);
    return this.http.get<PagedResponse<Task>>(`${this.API}/tasks`, { params });
  }

  /** GET /api/tasks/{id} — une tâche */
  getTaskById(id: number): Observable<Task> {
    return this.http.get<Task>(`${this.API}/tasks/${id}`);
  }

  /** GET /api/tasks/overdue — tâches en retard */
  getOverdueTasks(): Observable<Task[]> {
    return this.http.get<Task[]>(`${this.API}/tasks/overdue`);
  }

  /** GET /api/tasks/stats — statistiques */
  getStats(): Observable<TaskStats> {
    return this.http.get<TaskStats>(`${this.API}/tasks/stats`);
  }

  // ── CREATE ─────────────────────────────────────────────────

  /** POST /api/tasks — créer une tâche */
  createTask(request: TaskRequest): Observable<Task> {
    return this.http.post<Task>(`${this.API}/tasks`, request);
  }

  // ── UPDATE ─────────────────────────────────────────────────

  /** PUT /api/tasks/{id} — modifier une tâche */
  updateTask(id: number, request: TaskRequest): Observable<Task> {
    return this.http.put<Task>(`${this.API}/tasks/${id}`, request);
  }

  /** PATCH /api/tasks/{id}/status — changer le statut (drag-and-drop) */
  updateStatus(id: number, status: string): Observable<Task> {
    const body: StatusUpdate = { status: status as any };
    return this.http.patch<Task>(`${this.API}/tasks/${id}/status`, body);
  }

  // ── DELETE ─────────────────────────────────────────────────

  /** DELETE /api/tasks/{id} — supprimer une tâche */
  deleteTask(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API}/tasks/${id}`);
  }
}
