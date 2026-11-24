// src/app/ai/ai-panel.component.ts

import { ChangeDetectorRef, Component, OnInit, Inject, PLATFORM_ID } from '@angular/core';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { catchError, finalize, of, timeout } from 'rxjs';

import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDividerModule } from '@angular/material/divider';

import { AiService } from '../core/services/ai.service';
import { NotificationService } from '../core/services/notification.service';
import { AiAnalysisResponse, TaskSuggestion } from '../shared/models/ai.model';

/**
 * AiPanelComponent — Page d'analyse IA
 *
 * Affiche un bouton pour déclencher l'analyse des tâches actives,
 * puis présente le plan journalier et les suggestions ordonnées.
 */
@Component({
  selector: 'app-ai-panel',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatDividerModule,
  ],
  templateUrl: './ai-panel.component.html',
  styleUrls: ['./ai-panel.component.scss']
})
export class AiPanelComponent implements OnInit {

  private readonly STORAGE_KEY = 'ai-panel-last-result';

  isLoading = false;
  hasAnalyzed = false;
  errorMessage = '';
  result: AiAnalysisResponse | null = null;
  isBrowser: boolean;

  constructor(
    private aiService: AiService,
    private notification: NotificationService,
    private cdr: ChangeDetectorRef,
    @Inject(PLATFORM_ID) private platformId: object
  ) {
    this.isBrowser = isPlatformBrowser(this.platformId);
  }

  ngOnInit(): void {
    this.restoreLastResult();
  }

  /** Restore the last analysis result from sessionStorage */
  private restoreLastResult(): void {
    if (!this.isBrowser) return;
    try {
      const cached = sessionStorage.getItem(this.STORAGE_KEY);
      if (cached) {
        this.result = JSON.parse(cached);
        this.hasAnalyzed = true;
      }
    } catch (e) {
      sessionStorage.removeItem(this.STORAGE_KEY);
    }
  }

  /** Save the last analysis result to sessionStorage */
  private saveResult(response: AiAnalysisResponse): void {
    if (!this.isBrowser) return;
    try {
      sessionStorage.setItem(this.STORAGE_KEY, JSON.stringify(response));
    } catch (e) {
      // ignore storage errors
    }
  }

  analyze(): void {
    this.isLoading = true;
    this.hasAnalyzed = false;
    this.errorMessage = '';
    this.result = null;
    sessionStorage.removeItem(this.STORAGE_KEY);

    this.aiService.analyzeTasks().pipe(
      timeout(60000), // 60 secondes max
      catchError(err => {
        console.error('[AI Panel] analyze error:', err);
        const msg = err.error?.message || err.message || 'Service IA indisponible';
        this.errorMessage = msg;
        this.notification.error(msg);
        return of(null);
      }),
      finalize(() => {
        this.isLoading = false;
        this.hasAnalyzed = true;
        // App zoneless : il faut signaler à Angular de rafraîchir la vue
        this.cdr.markForCheck();
      })
    ).subscribe(response => {
      if (response) {
        this.result = response;
        this.saveResult(response);
        this.notification.success(`Analyse IA terminée (${response.analyzedCount} tâche(s))`);
      }
    });
  }

  /** Clear cached result and reset the panel */
  reset(): void {
    this.result = null;
    this.hasAnalyzed = false;
    this.errorMessage = '';
    if (this.isBrowser) {
      sessionStorage.removeItem(this.STORAGE_KEY);
    }
  }

  getScoreClass(score: number): string {
    if (score >= 8) return 'score-high';
    if (score >= 5) return 'score-medium';
    return 'score-low';
  }

  getOrderedSuggestions(): TaskSuggestion[] {
    if (!this.result?.suggestions) return [];
    return [...this.result.suggestions]
      .sort((a, b) => a.recommendedOrder - b.recommendedOrder);
  }
}
