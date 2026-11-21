// src/app/shared/components/layout/layout.component.ts

import { Component }   from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { NavbarComponent } from '../navbar/navbar.component';

/**
 * LayoutComponent — Enveloppe toutes les pages protégées
 *
 * Structure :
 *   <app-navbar>   ← barre de navigation en haut
 *   <main>         ← contenu de la page (router-outlet)
 *
 * Utilisé dans app-routing.module.ts comme composant parent
 * de toutes les routes protégées (tasks, list, analytics).
 */
@Component({
  selector:    'app-layout',
  templateUrl: './layout.component.html',
  styleUrls:   ['./layout.component.scss'],
  standalone:  true,
  imports: [
    CommonModule,
    RouterModule,
    NavbarComponent,
  ]
})
export class LayoutComponent {}
