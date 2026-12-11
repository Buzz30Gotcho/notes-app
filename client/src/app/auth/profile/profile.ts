import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';

import { UserResponse } from '../auth.models';
import { AuthService } from '../auth.service';

/**
 * Page profil : affiche l'utilisateur connecté (GET /users/me) et permet de se déconnecter.
 */
@Component({
  selector: 'app-profile',
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class Profile implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly user = signal<UserResponse | null>(null);
  protected readonly errorMessage = signal<string | null>(null);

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
}
