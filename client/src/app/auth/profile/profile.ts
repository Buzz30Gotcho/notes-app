import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';

import { UserResponse } from '../auth.models';
import { AuthService } from '../auth.service';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

/**
 * Page profil : affiche l'utilisateur connecté (GET /users/me) et permet de se déconnecter.
 */
@Component({
  selector: 'app-profile',
  templateUrl: './profile.html',
  styleUrl: './profile.css',
  imports: [ReactiveFormsModule],
})
export class Profile implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  protected readonly user = signal<UserResponse | null>(null);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly editing = signal(false);
  protected readonly saving = signal(false);
  protected readonly saveError = signal<string | null>(null);
  protected readonly form = this.fb.nonNullable.group({
    displayName: ['', Validators.maxLength(50)],
  });

  /** Appelé automatiquement par Angular à l'affichage de la page. */
  ngOnInit(): void {
    this.authService.me().subscribe({
      next: (user) => this.user.set(user),
      error: (err: HttpErrorResponse) => {
        if (err.status === 401) {
          // Cookie expiré ou invalide : on oublie l'utilisateur et on renvoie vers la connexion.
          this.authService.clearSession();
          this.router.navigateByUrl('/login');
        } else {
          this.errorMessage.set('Impossible de charger le profil. Réessayez plus tard.');
        }
      },
    });
  }

  protected logout(): void {
    this.authService.logout().subscribe(() => this.router.navigateByUrl('/login'));
  }

  protected startEdit(): void {
    this.form.setValue({ displayName: this.user()?.displayName ?? '' });
    this.saveError.set(null);
    this.editing.set(true);
  }

  protected cancelEdit(): void {
    this.editing.set(false);
  }

  protected save(): void {
    if (this.form.invalid || this.saving()) {
      return;
    }
    this.saving.set(true);
    this.saveError.set(null);

    // Champ vide (ou que des espaces) -> null : le back efface le nom affiché.
    const displayName = this.form.getRawValue().displayName.trim() || null;

    this.authService.updateProfile({ displayName }).subscribe({
      next: (updated) => {
        this.user.set(updated);
        this.editing.set(false);
        this.saving.set(false);
      },
      error: () => {
        this.saveError.set("Impossible d'enregistrer. 50 caractères maximum.");
        this.saving.set(false);
      },
    });
  }
}
