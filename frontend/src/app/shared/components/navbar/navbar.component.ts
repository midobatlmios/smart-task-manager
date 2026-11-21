// src/app/shared/components/navbar/navbar.component.ts

import { Component, OnInit }  from '@angular/core';
import { CommonModule }        from '@angular/common';
import { RouterModule, Router, NavigationEnd } from '@angular/router';
import { filter }              from 'rxjs/operators';

import { MatToolbarModule }  from '@angular/material/toolbar';
import { MatButtonModule }   from '@angular/material/button';
import { MatIconModule }     from '@angular/material/icon';
import { MatMenuModule }     from '@angular/material/menu';
import { MatTooltipModule }  from '@angular/material/tooltip';
import { MatDividerModule }  from '@angular/material/divider';

import { AuthService }       from '../../../core/services/auth.service';
import { ThemeService }      from '../../../core/services/theme.service';
import { User }              from '../../models/user.model';

/**
 * NavbarComponent — Barre de navigation principale
 *
 * Contient :
 *  - Logo + nom de l'app
 *  - Liens Kanban / Liste / Analytics avec lien actif
 *  - Avatar avec initiales + menu dropdown (profil + logout)
 */
@Component({
  selector:    'app-navbar',
  templateUrl: './navbar.component.html',
  styleUrls:   ['./navbar.component.scss'],
  standalone:  true,
  imports: [
    CommonModule,
    RouterModule,
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatTooltipModule,
    MatDividerModule,
  ]
})
export class NavbarComponent implements OnInit {

  currentUser: User | null = null;
  activeRoute = '';
  currentTheme: 'light' | 'dark' = 'light';

  navLinks = [
    { path: '/tasks',     label: 'Kanban',    icon: 'view_kanban' },
    { path: '/list',      label: 'Liste',     icon: 'list'        },
    { path: '/analytics', label: 'Analytics', icon: 'bar_chart'   },
    { path: '/ai',        label: 'IA',        icon: 'auto_awesome'},
  ];

  constructor(
    private authService: AuthService,
    private themeService: ThemeService,
    private router:      Router
  ) {}

  ngOnInit(): void {
    // Écouter les changements d'utilisateur connecté
    this.authService.currentUser$.subscribe(user => {
      this.currentUser = user;
    });

    // Synchroniser le toggle avec le thème courant
    this.currentTheme = this.themeService.currentTheme;
    this.themeService.theme$.subscribe(theme => {
      this.currentTheme = theme;
    });

    // Suivre la route active pour le style du lien actif
    this.router.events
      .pipe(filter(e => e instanceof NavigationEnd))
      .subscribe((e: any) => {
        this.activeRoute = e.urlAfterRedirects;
      });

    // Initialiser avec la route courante
    this.activeRoute = this.router.url;
  }

  /** Retourne les initiales de l'utilisateur pour l'avatar (ex: "YN") */
  getInitials(): string {
    if (!this.currentUser?.fullName) return '?';
    return this.currentUser.fullName
      .split(' ')
      .map(n => n[0])
      .join('')
      .toUpperCase()
      .slice(0, 2);
  }

  /** Vérifie si un lien de navigation est actif */
  isActive(path: string): boolean {
    return this.activeRoute.startsWith(path);
  }

  /** Déconnecte l'utilisateur et redirige vers /login */
  logout(): void {
    this.authService.logout();
  }

  /** Bascule entre le thème clair et sombre */
  toggleTheme(): void {
    this.themeService.toggle();
  }
}
