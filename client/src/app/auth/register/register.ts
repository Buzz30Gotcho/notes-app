import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { ApiError, SERVER_UNREACHABLE } from '../auth.models';
import { AuthService } from '../auth.service';

/**
 * Formulaire d'inscription. Appelle POST /auth/register : l'API pose le cookie JWT,
 * l'utilisateur est donc directement connecté et on l'envoie sur ses notes.
 * Affiche les erreurs (400 données invalides, 409 e-mail déjà utilisé, serveur injoignable).
 */
@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.css',
})
export class Register {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly loading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    displayName: ['', [Validators.maxLength(50)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
  });

  protected submit(): void {
    this.errorMessage.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.authService.register(this.form.getRawValue()).subscribe({
      next: () => {
        this.loading.set(false);
        // Compte créé ET connecté (cookie posé par l'API) : direction les notes.
        this.router.navigateByUrl('/notes');
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        const apiError = err.error as ApiError | null;

        if (err.status === 409) {
          this.errorMessage.set(apiError?.message ?? 'Cette adresse e-mail est déjà utilisée.');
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
