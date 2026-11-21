// src/app/core/services/theme.service.ts

import { Injectable, Inject, PLATFORM_ID } from '@angular/core';
import { BehaviorSubject, Observable } from 'rxjs';
import { isPlatformBrowser } from '@angular/common';

export type Theme = 'light' | 'dark';

/**
 * ThemeService — Gestion du thème clair/sombre
 *
 *  - Persiste le choix dans localStorage
 *  - Applique un attribut `data-theme` sur <html>
 *  - Expose un BehaviorSubject pour réagir aux changements
 *  - Compatible SSR (ne touche au DOM que dans le navigateur)
 */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly STORAGE_KEY = 'stm-theme';
  private readonly themeSubject: BehaviorSubject<Theme>;

  /** Flux du thème actuel */
  theme$: Observable<Theme>;

  /** Valeur courante du thème */
  currentTheme: Theme;

  constructor(@Inject(PLATFORM_ID) private platformId: object) {
    const saved = isPlatformBrowser(this.platformId)
      ? (localStorage.getItem(this.STORAGE_KEY) as Theme | null)
      : null;

    const initial: Theme = saved === 'dark' ? 'dark' : 'light';

    this.themeSubject = new BehaviorSubject<Theme>(initial);
    this.theme$ = this.themeSubject.asObservable();
    this.currentTheme = initial;

    this.applyTheme(initial);
  }

  /** Bascule entre clair et sombre */
  toggle(): void {
    const next: Theme = this.currentTheme === 'light' ? 'dark' : 'light';
    this.setTheme(next);
  }

  /** Applique explicitement un thème */
  setTheme(theme: Theme): void {
    this.currentTheme = theme;
    this.themeSubject.next(theme);
    this.applyTheme(theme);

    if (isPlatformBrowser(this.platformId)) {
      localStorage.setItem(this.STORAGE_KEY, theme);
    }
  }

  private applyTheme(theme: Theme): void {
    if (isPlatformBrowser(this.platformId)) {
      document.documentElement.setAttribute('data-theme', theme);
    }
  }
}
