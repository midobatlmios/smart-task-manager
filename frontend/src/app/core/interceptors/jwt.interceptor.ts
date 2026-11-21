// src/app/core/interceptors/jwt.interceptor.ts

import { Inject, Injectable, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import {
  HttpRequest,
  HttpHandler,
  HttpEvent,
  HttpInterceptor,
  HttpErrorResponse
} from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Router } from '@angular/router';

/**
 * JwtInterceptor — Ajoute automatiquement le token JWT
 * dans le header Authorization de chaque requête HTTP.
 *
 * Sans cet interceptor, il faudrait ajouter le header
 * manuellement dans chaque appel de service — très répétitif.
 *
 * Flux :
 *   Angular HttpClient → JwtInterceptor → Spring Boot API
 *   Chaque requête reçoit : Authorization: Bearer <token>
 *
 * Enregistré dans app.module.ts comme HTTP_INTERCEPTORS.
 */
@Injectable()
export class JwtInterceptor implements HttpInterceptor {

  // Clé utilisée pour stocker le token dans localStorage
  // Doit être la même dans AuthService
  private readonly TOKEN_KEY = 'auth_token';

  private isBrowser: boolean;

  constructor(
    private router: Router,
    @Inject(PLATFORM_ID) private platformId: object
  ) {
    this.isBrowser = isPlatformBrowser(this.platformId);
  }

  intercept(
    request: HttpRequest<unknown>,
    next: HttpHandler
  ): Observable<HttpEvent<unknown>> {

    // 1. Récupérer le token depuis localStorage (uniquement dans le navigateur)
    const token = this.isBrowser ? localStorage.getItem(this.TOKEN_KEY) : null;

    // 2. Si token présent → cloner la requête avec le header
    if (token) {
      request = request.clone({
        setHeaders: {
          Authorization: `Bearer ${token}`
        }
      });
    }

    // 3. Passer la requête (modifiée ou non) au handler suivant
    return next.handle(request).pipe(
      catchError((error: HttpErrorResponse) => {

        // 4. Si 401 Unauthorized → token expiré ou invalide
        //    Supprimer le token et rediriger vers /login
        if (error.status === 401 && this.isBrowser) {
          localStorage.removeItem(this.TOKEN_KEY);
          localStorage.removeItem('current_user');
          this.router.navigate(['/login']);
        }

        return throwError(() => error);
      })
    );
  }
}
