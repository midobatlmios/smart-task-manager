// src/app/core/services/ai.service.ts

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AiAnalysisResponse } from '../../shared/models/ai.model';

/**
 * AiService — Appel l'endpoint IA du backend Spring Boot
 *
 * POST /api/ai/suggest analyse les tâches actives de l'utilisateur
 * connecté et retourne des suggestions + un plan journalier.
 * Le JWT est injecté automatiquement par JwtInterceptor.
 */
@Injectable({ providedIn: 'root' })
export class AiService {

  private readonly API = environment.apiUrl;

  constructor(private http: HttpClient) {}

  /** POST /api/ai/suggest */
  analyzeTasks(): Observable<AiAnalysisResponse> {
    return this.http.post<AiAnalysisResponse>(`${this.API}/ai/suggest`, {});
  }
}
