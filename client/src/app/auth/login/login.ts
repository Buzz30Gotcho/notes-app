import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { ApiError, SERVER_UNREACHABLE } from '../auth.models';
import { AuthService } from '../auth.service';

/**
 * Formulaire de connexion. Appelle POST /auth/login (l'API pose le cookie JWT)
 * puis redirige vers les notes. Affiche les erreurs (400 données invalides, 401 identifiants invalides).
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
      next: () => {
        this.loading.set(false);
        // L'API a posé le cookie access_token : le navigateur l'enverra tout seul ensuite.
        this.router.navigateByUrl('/notes');
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        const apiError = err.error as ApiError | null;

        if (err.status === 401) {
          this.errorMessage.set(apiError?.message ?? 'Adresse e-mail ou mot de passe invalide.');
        } else if (err.status === 400) {
          this.errorMessage.set(apiError?.message ?? 'Les données envoyées sont invalides.');
        } else if (err.status === 0) {
          this.errorMessage.set(SERVER_UNREACHABLE);
        } else {
          this.errorMessage.set('Une erreur est survenue. Réessayez plus tard.');
        }
      },
    });
  }
}
