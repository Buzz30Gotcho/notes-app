import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { API_BASE_URL } from '../api.config';
import { AuthService } from './auth.service';

/** Cookie posé par l'API (lisible en JS) et header attendu par Spring Security. */
export const XSRF_COOKIE = 'XSRF-TOKEN';
export const XSRF_HEADER = 'X-XSRF-TOKEN';

/** Méthodes qui modifient des données : elles doivent porter le jeton CSRF. */
const UNSAFE_METHODS = ['POST', 'PUT', 'PATCH', 'DELETE'];

/** Lit la valeur d'un cookie (document.cookie = "a=1; b=2"). */
export function readCookie(name: string): string | null {
  const prefix = `${name}=`;
  const found = document.cookie.split('; ').find((cookie) => cookie.startsWith(prefix));
  return found ? decodeURIComponent(found.substring(prefix.length)) : null;
}

/**
 * Pour chaque requête vers NOTRE API :
 * 1. withCredentials: true -> le navigateur envoie les cookies (access_token, XSRF-TOKEN)
 *    alors que le front (localhost:4200) et l'API (localhost:8087) n'ont pas la même origine ;
 * 2. pour POST/PATCH/DELETE, recopie le cookie XSRF-TOKEN dans le header X-XSRF-TOKEN
 *    (protection CSRF : un autre site ne peut pas lire ce cookie, donc pas fabriquer le header) ;
 * 3. sur une réponse 401 (cookie expiré ou absent), oublie l'utilisateur et renvoie vers /login.
 *
 * NB : Angular a un mécanisme XSRF intégré, mais il ignore les URL absolues
 * (http://localhost:8087/...). D'où cet interceptor.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  // Requête vers un autre site : on ne touche à rien (jamais de cookie ni de jeton).
  if (!req.url.startsWith(API_BASE_URL)) {
    return next(req);
  }

  const authService = inject(AuthService);
  const router = inject(Router);

  let headers = req.headers;
  const xsrfToken = readCookie(XSRF_COOKIE);
  if (xsrfToken && UNSAFE_METHODS.includes(req.method)) {
    headers = headers.set(XSRF_HEADER, xsrfToken);
  }

  const apiReq = req.clone({ withCredentials: true, headers });

  return next(apiReq).pipe(
    catchError((err: unknown) => {
      // 401 sur /auth/login = mauvais mot de passe : c'est la page de connexion qui gère.
      const isAuthRoute = req.url.startsWith(`${API_BASE_URL}/auth/`);
      if (err instanceof HttpErrorResponse && err.status === 401 && !isAuthRoute) {
        authService.clearSession();
        router.navigateByUrl('/login');
      }
      return throwError(() => err);
    }),
  );
};
