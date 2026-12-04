import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from './auth.service';

/**
 * Protège une page : si personne n'est connecté (pas de token), on redirige vers /login
 * au lieu d'afficher la page.
 */
export const authGuard: CanActivateFn = () => {
  if (inject(AuthService).isLoggedIn()) {
    return true;
  }
  return inject(Router).parseUrl('/login');
};
