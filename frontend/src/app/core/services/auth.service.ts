// src/app/core/services/auth.service.ts

import { Inject, Injectable, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  LoginRequest,
  RegisterRequest,
  AuthResponse,
  User
} from '../../shared/models/user.model';

/**
 * AuthService — Gère l'authentification de bout en bout
 *
 * Responsabilités :
 *  - register()       → POST /api/auth/register
 *  - login()          → POST /api/auth/login
 *  - logout()         → supprime le token et redirige
 *  - isLoggedIn()     → vérifie si un token existe
 *  - getCurrentUser() → retourne l'utilisateur connecté
 *
 * Le token JWT est stocké dans localStorage.
 * Un BehaviorSubject currentUser$ permet aux composants
 * de réagir aux changements de connexion (ex: navbar).
 */
@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private readonly TOKEN_KEY = 'auth_token';
  private readonly USER_KEY  = 'current_user';
  private readonly API_URL   = environment.apiUrl;

  private currentUserSubject: BehaviorSubject<User | null>;
  currentUser$: Observable<User | null>;
  private isBrowser: boolean;

  constructor(
    private http:   HttpClient,
    private router: Router,
    @Inject(PLATFORM_ID) private platformId: object
  ) {
    this.isBrowser = isPlatformBrowser(this.platformId);
    this.currentUserSubject = new BehaviorSubject<User | null>(
      this.getUserFromStorage()
    );
    this.currentUser$ = this.currentUserSubject.asObservable();
  }

  // ── Inscription ───────────────────────────────────────────

  /**
   * Inscrit un nouvel utilisateur.
   * En cas de succès : stocke le token et redirige vers /tasks.
   */
  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.API_URL}/auth/register`, request)
      .pipe(tap(response => this.handleAuthSuccess(response)));
  }

  // ── Connexion ─────────────────────────────────────────────

  /**
   * Connecte un utilisateur existant.
   * En cas de succès : stocke le token et redirige vers /tasks.
   */
  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.API_URL}/auth/login`, request)
      .pipe(tap(response => this.handleAuthSuccess(response)));
  }

  // ── Déconnexion ───────────────────────────────────────────

  /**
   * Déconnecte l'utilisateur :
   * - Supprime le token du localStorage
   * - Émet null dans currentUser$
   * - Redirige vers /login
   */
  logout(): void {
    if (this.isBrowser) {
      localStorage.removeItem(this.TOKEN_KEY);
      localStorage.removeItem(this.USER_KEY);
    }
    this.currentUserSubject.next(null);
    this.router.navigate(['/login']);
  }

  // ── Helpers ───────────────────────────────────────────────

  /** Vérifie si l'utilisateur est connecté (token présent) */
  isLoggedIn(): boolean {
    if (!this.isBrowser) return false;
    return !!localStorage.getItem(this.TOKEN_KEY);
  }

  /** Retourne le token JWT stocké */
  getToken(): string | null {
    if (!this.isBrowser) return null;
    return localStorage.getItem(this.TOKEN_KEY);
  }

  /** Retourne l'utilisateur connecté (depuis le BehaviorSubject) */
  getCurrentUser(): User | null {
    return this.currentUserSubject.value;
  }

  // ── Privé ─────────────────────────────────────────────────

  /**
   * Appelé après un login ou register réussi.
   * Stocke le token + les infos utilisateur, met à jour le BehaviorSubject.
   */
  private handleAuthSuccess(response: AuthResponse): void {
    if (this.isBrowser) {
      localStorage.setItem(this.TOKEN_KEY, response.token);
      localStorage.setItem(this.USER_KEY, JSON.stringify(response.user));
    }
    this.currentUserSubject.next(response.user);
  }

  /** Charge l'utilisateur depuis localStorage au démarrage de l'app */
  private getUserFromStorage(): User | null {
    if (!this.isBrowser) return null;
    const userStr = localStorage.getItem(this.USER_KEY);
    return userStr ? JSON.parse(userStr) : null;
  }
}
