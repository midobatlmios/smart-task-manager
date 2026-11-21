import { Routes } from '@angular/router';

import { AuthGuard } from './core/guards/auth.guard';
import { LayoutComponent } from './shared/components/layout/layout.component';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () =>
      import('./auth/login/login.component')
        .then((m) => m.LoginComponent)
  },
  {
    path: 'register',
    loadComponent: () =>
      import('./auth/register/register.component')
        .then((m) => m.RegisterComponent)
  },
  {
    path: '',
    component: LayoutComponent,
    canActivate: [AuthGuard],
    children: [
      {
        path: 'tasks',
        loadComponent: () =>
          import('./tasks/kanban/kanban.component')
            .then((m) => m.KanbanComponent)
      },
      {
        path: 'list',
        loadComponent: () =>
          import('./tasks/task-list/task-list.component')
            .then((m) => m.TaskListComponent)
      },
      {
        path: 'analytics',
        loadComponent: () =>
          import('./analytics/dashboard.component')
            .then((m) => m.DashboardComponent)
      },
      {
        path: 'ai',
        loadComponent: () =>
          import('./ai/ai-panel.component')
            .then((m) => m.AiPanelComponent)
      },
      {
        path: '',
        redirectTo: 'tasks',
        pathMatch: 'full'
      }
    ]
  },
  {
    path: '**',
    redirectTo: '/tasks'
  }
];
