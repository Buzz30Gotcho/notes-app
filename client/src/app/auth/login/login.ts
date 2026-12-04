import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { ApiError } from '../auth.models';
import { AuthService } from '../auth.service';

/**
 * Formulaire de connexion. Appelle POST /auth/login, garde le token reçu
 * puis redirige vers le profil. Affiche les erreurs (400 données invalides, 401 identifiants invalides).
 */
@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly loading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
  });

  protected submit(): void {
    this.errorMessage.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.authService.login(this.form.getRawValue()).subscribe({
      next: (response) => {
        this.loading.set(false);
        // On garde le token : il sera envoyé avec les prochaines requêtes.
        this.authService.saveToken(response.accessToken);
        this.router.navigateByUrl('/profile');
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        const apiError = err.error as ApiError | null;

        if (err.status === 401) {
          this.errorMessage.set(apiError?.message ?? 'Adresse e-mail ou mot de passe invalide.');
        } else if (err.status === 400) {
          this.errorMessage.set(apiError?.message ?? 'Les données envoyées sont invalides.');
        } else {
          this.errorMessage.set('Une erreur est survenue. Réessayez plus tard.');
        }
      },
    });
  }
}
