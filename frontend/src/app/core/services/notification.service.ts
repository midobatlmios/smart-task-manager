// src/app/core/services/notification.service.ts

import { Injectable } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

/**
 * NotificationService — Affiche des messages toast via MatSnackBar
 *
 * Utilisé partout dans l'app pour confirmer les actions :
 *   "Tâche créée ✓"
 *   "Tâche supprimée ✓"
 *   "Analyse IA terminée ✓"
 *   "Erreur : ..."
 */
@Injectable({
  providedIn: 'root'
})
export class NotificationService {

  constructor(private snackBar: MatSnackBar) {}

  /** Message de succès — fond vert, 3 secondes */
  success(message: string): void {
    this.snackBar.open(`✓  ${message}`, 'Fermer', {
      duration:           3000,
      horizontalPosition: 'end',
      verticalPosition:   'bottom',
      panelClass:         ['snackbar-success']
    });
  }

  /** Message d'erreur — fond rouge, 5 secondes */
  error(message: string): void {
    this.snackBar.open(`✗  ${message}`, 'Fermer', {
      duration:           5000,
      horizontalPosition: 'end',
      verticalPosition:   'bottom',
      panelClass:         ['snackbar-error']
    });
  }

  /** Message d'information — fond gris, 3 secondes */
  info(message: string): void {
    this.snackBar.open(`ℹ  ${message}`, 'Fermer', {
      duration:           3000,
      horizontalPosition: 'end',
      verticalPosition:   'bottom'
    });
  }
}
