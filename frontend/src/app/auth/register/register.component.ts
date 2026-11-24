// src/app/auth/register/register.component.ts

import { ChangeDetectorRef, Component, OnInit }          from '@angular/core';
import { CommonModule }               from '@angular/common';
import { RouterModule }               from '@angular/router';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators, AbstractControl } from '@angular/forms';
import { Router }                     from '@angular/router';

import { MatCardModule }      from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule }     from '@angular/material/input';
import { MatButtonModule }    from '@angular/material/button';
import { MatIconModule }      from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { AuthService }         from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';

/**
 * RegisterComponent — Page d'inscription
 *
 * Fonctionnalités :
 * - Formulaire : nom complet, email, mot de passe, confirmation
 * - Validation : email unique, password min 8 chars + 1 majuscule + 1 chiffre
 * - Confirmation mot de passe (validator custom)
 * - Appel AuthService.register() → backend → JWT → /tasks
 */
@Component({
  selector:    'app-register',
  templateUrl: './register.component.html',
  styleUrls:   ['./register.component.scss'],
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
export class RegisterComponent implements OnInit {

  registerForm!:   FormGroup;
  isLoading      = false;
  hidePassword   = true;
  hideConfirm    = true;
  errorMessage   = '';

  constructor(
    private fb:           FormBuilder,
    private authService:  AuthService,
    private notification: NotificationService,
    private cdr:          ChangeDetectorRef,
    private router:       Router
  ) {}

  ngOnInit(): void {
    if (this.authService.isLoggedIn()) {
      this.router.navigate(['/tasks']);
      return;
    }

    this.registerForm = this.fb.group(
      {
        fullName: ['', [
          Validators.required,
          Validators.minLength(2),
          Validators.maxLength(100)
        ]],
        email: ['', [
          Validators.required,
          Validators.email
        ]],
        password: ['', [
          Validators.required,
          Validators.minLength(8),
          // Min 1 majuscule + 1 chiffre (même règle que le backend)
          Validators.pattern('^(?=.*[A-Z])(?=.*\\d).{8,}$')
        ]],
        confirmPassword: ['', Validators.required]
      },
      // Validator de groupe : vérifie que les 2 mots de passe correspondent
      { validators: this.passwordMatchValidator }
    );
  }

  // ── Getters pour le template ──────────────────────────────
  get fullNameControl()       { return this.registerForm.get('fullName'); }
  get emailControl()          { return this.registerForm.get('email'); }
  get passwordControl()       { return this.registerForm.get('password'); }
  get confirmPasswordControl(){ return this.registerForm.get('confirmPassword'); }

  // ── Validator custom : mots de passe identiques ───────────
  private passwordMatchValidator(group: AbstractControl) {
    const password        = group.get('password')?.value;
    const confirmPassword = group.get('confirmPassword')?.value;
    return password === confirmPassword ? null : { passwordMismatch: true };
  }

  // ── Soumission ────────────────────────────────────────────
  onSubmit(): void {
    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      return;
    }

    this.isLoading    = true;
    this.errorMessage = '';

    const { fullName, email, password } = this.registerForm.value;

    this.authService.register({ fullName, email, password }).subscribe({
      next: () => {
        this.notification.success('Compte créé avec succès ! Bienvenue 🎉');
        this.router.navigate(['/tasks']);
      },
      error: (err) => {
        this.isLoading    = false;
        this.errorMessage = err.error?.message
          || 'Une erreur s\'est produite lors de l\'inscription.';
        this.cdr.markForCheck(); // app zoneless : rafraîchir la vue
      }
    });
  }
}
