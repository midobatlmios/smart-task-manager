// src/app/analytics/dashboard.component.ts

import { ChangeDetectorRef, Component, OnInit, Inject, PLATFORM_ID } from '@angular/core';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { catchError, of, timeout } from 'rxjs';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';

import { AnalyticsService } from '../core/services/analytics.service';
import { NotificationService } from '../core/services/notification.service';
import { AnalyticsSummary, OverdueTaskItem } from '../shared/models/ai.model';

/**
 * DashboardComponent — Page Analytics avec données réelles du backend
 *
 * Affiche :
 *  - KPI cards (total, en cours, terminées, taux, retard, score IA)
 *  - Graphique simple de répartition par statut
 *  - Graphique de répartition par priorité
 *  - Tendance hebdomadaire
 *  - Tableau des tâches en retard
 */
@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatTableModule,
  ],
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.scss']
})
export class DashboardComponent implements OnInit {

  summary: AnalyticsSummary | null = null;
  isLoading = true;

  overdueColumns = ['title', 'priority', 'dueDate', 'daysLate'];

  isBrowser: boolean;

  constructor(
    private analyticsService: AnalyticsService,
    private notification: NotificationService,
    private cdr: ChangeDetectorRef,
    @Inject(PLATFORM_ID) private platformId: object
  ) {
    this.isBrowser = isPlatformBrowser(this.platformId);
  }

  ngOnInit(): void {
    if (this.isBrowser) {
      this.loadAnalytics();
    }
  }

  loadAnalytics(): void {
    this.isLoading = true;
    this.analyticsService.getSummary().pipe(
      timeout(30000),
      catchError(err => {
        console.error('[Analytics] load error:', err);
        this.notification.error('Impossible de charger les analytics');
        return of(null);
      })
    ).subscribe(data => {
      if (data) this.summary = data;
      this.isLoading = false;
      this.cdr.detectChanges();
    });
  }

  getPriorityClass(priority: string): string {
    return `badge-priority ${priority}`;
  }

  getPriorityLabel(priority: string): string {
    const labels: Record<string, string> = {
      LOW: 'Faible', MEDIUM: 'Moyen', HIGH: 'Élevé', URGENT: 'Urgent'
    };
    return labels[priority] || priority;
  }

  getStatusBarWidth(count: number): string {
    if (!this.summary || this.summary.totalTasks === 0) return '0%';
    return `${(count / this.summary.totalTasks) * 100}%`;
  }
}
