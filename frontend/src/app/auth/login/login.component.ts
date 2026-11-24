// src/app/auth/login/login.component.ts

import { ChangeDetectorRef, Component, OnInit }          from '@angular/core';
import { CommonModule }               from '@angular/common';
import { RouterModule }               from '@angular/router';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute }     from '@angular/router';

// Angular Material
import { MatCardModule }      from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule }     from '@angular/material/input';
import { MatButtonModule }    from '@angular/material/button';
import { MatIconModule }      from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { AuthService }           from '../../core/services/auth.service';
import { NotificationService }   from '../../core/services/notification.service';

/**
 * LoginComponent — Page de connexion
 *
 * Fonctionnalités :
 * - Formulaire avec validation email + mot de passe
 * - Toggle afficher/masquer le mot de passe
 * - Appel AuthService.login() → backend → JWT stocké
 * - Redirection vers /tasks (ou returnUrl si AuthGuard a redirigé)
 * - Messages d'erreur inline sur les champs
 * - Spinner pendant le chargement
 */
@Component({
  selector:    'app-login',
  templateUrl: './login.component.html',
  styleUrls:   ['./login.component.scss'],
  standalone:  true,
  imports: [
    CommonModule,
    RouterModule,
    ReactiveFormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
  ]
})
export class LoginComponent implements OnInit {

  loginForm!:      FormGroup;
  isLoading      = false;
  hidePassword   = true;
  errorMessage   = '';
  returnUrl      = '/tasks';

  constructor(
    private fb:           FormBuilder,
    private authService:  AuthService,
    private notification: NotificationService,
    private cdr:          ChangeDetectorRef,
    private router:       Router,
    private route:        ActivatedRoute
  ) {}

  ngOnInit(): void {
    // Si déjà connecté → rediriger directement
    if (this.authService.isLoggedIn()) {
      this.router.navigate(['/tasks']);
      return;
    }

    // Récupérer l'URL de retour si AuthGuard a redirigé
    this.returnUrl = this.route.snapshot.queryParams['returnUrl'] || '/tasks';

    // Initialiser le formulaire avec validation
    this.loginForm = this.fb.group({
      email: ['', [
        Validators.required,
        Validators.email
      ]],
      password: ['', [
        Validators.required,
        Validators.minLength(8)
      ]]
    });
  }

  // ── Getters pour les messages d'erreur dans le template ──
  get emailControl()    { return this.loginForm.get('email'); }
  get passwordControl() { return this.loginForm.get('password'); }

  // ── Soumission du formulaire ──────────────────────────────
  onSubmit(): void {
    // Valider le formulaire
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }

    this.isLoading    = true;
    this.errorMessage = '';

    this.authService.login(this.loginForm.value).subscribe({
      next: () => {
        this.notification.success('Connexion réussie ! Bienvenue 👋');
        this.router.navigate([this.returnUrl]);
      },
      error: (err) => {
        this.isLoading = false;
        // Afficher le message d'erreur du backend
        this.errorMessage = err.error?.message
          || 'Email ou mot de passe incorrect.';
        this.cdr.markForCheck(); // app zoneless : rafraîchir la vue
      }
    });
  }
}
