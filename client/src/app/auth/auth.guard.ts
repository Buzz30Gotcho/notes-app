import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';

import { AuthService } from './auth.service';

/**
 * Protège une page : si personne n'est connecté, on redirige vers /login
 * au lieu d'afficher la page.
 * Le front ne peut pas lire le cookie HttpOnly : après un rechargement, on demande
 * donc à l'API (GET /users/me) si la session est toujours valide.
 */
export const authGuard: CanActivateFn = () => {
  const router = inject(Router);
  return inject(AuthService)
    .checkSession()
    .pipe(map((loggedIn) => (loggedIn ? true : router.parseUrl('/login'))));
};

/**
 * Pages réservées aux visiteurs (ex. : la page d'accueil) : un utilisateur déjà
 * connecté n'a pas besoin de la vitrine, on l'envoie directement sur ses notes.
 */
export const guestGuard: CanActivateFn = () => {
  const router = inject(Router);
  return inject(AuthService)
    .checkSession()
    .pipe(map((loggedIn) => (loggedIn ? router.parseUrl('/notes') : true)));
};
