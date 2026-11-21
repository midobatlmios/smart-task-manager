// src/app/core/services/analytics.service.ts

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AnalyticsSummary } from '../../shared/models/ai.model';

/**
 * AnalyticsService — Appel l'endpoint analytics du backend
 *
 * GET /api/analytics/summary retourne toutes les statistiques
 * du dashboard (KPIs, graphiques, tâches en retard).
 */
@Injectable({ providedIn: 'root' })
export class AnalyticsService {

  private readonly API = environment.apiUrl;

  constructor(private http: HttpClient) {}

  /** GET /api/analytics/summary */
  getSummary(): Observable<AnalyticsSummary> {
    return this.http.get<AnalyticsSummary>(`${this.API}/analytics/summary`);
  }
}
