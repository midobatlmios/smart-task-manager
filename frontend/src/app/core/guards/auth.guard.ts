// src/app/core/guards/auth.guard.ts

import { Inject, Injectable, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import {
  CanActivate,
  ActivatedRouteSnapshot,
  RouterStateSnapshot,
  Router
} from '@angular/router';

/**
 * AuthGuard — Protège les routes qui nécessitent une connexion.
 *
 * Appliqué sur les routes : /tasks, /analytics, /ai
 * Si l'utilisateur n'est pas connecté → redirige vers /login
 * Si l'utilisateur est connecté → laisse passer
 *
 * Utilisé dans app-routing.module.ts :
 *   { path: 'tasks', component: KanbanComponent, canActivate: [AuthGuard] }
 */
@Injectable({
  providedIn: 'root'
})
export class AuthGuard implements CanActivate {

  private readonly TOKEN_KEY = 'auth_token';

  constructor(
    private router: Router,
    @Inject(PLATFORM_ID) private platformId: object
  ) {}

  canActivate(
    route: ActivatedRouteSnapshot,
    state: RouterStateSnapshot
  ): boolean {
    const isBrowser = isPlatformBrowser(this.platformId);

    if (!isBrowser) {
      // Option A : Laisser le serveur rendre la page (shell).
      // Le client gérera la redirection réelle après l'hydratation si aucun token n'est trouvé.
      return true;
    }

    // Vérifier si un token existe dans localStorage
    const token = localStorage.getItem(this.TOKEN_KEY);

    if (token) {
      // Token présent → autoriser l'accès
      return true;
    }

    // Pas de token → rediriger vers /login
    // Garder l'URL demandée pour y revenir après connexion
    this.router.navigate(['/login'], {
      queryParams: { returnUrl: state.url }
    });
    return false;
  }
}
