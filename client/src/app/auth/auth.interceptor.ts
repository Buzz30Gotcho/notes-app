import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';

import { API_BASE_URL } from '../api.config';
import { AuthService } from './auth.service';

/**
 * Ajoute automatiquement "Authorization: Bearer <token>" à chaque requête vers l'API,
 * si l'utilisateur est connecté. C'est le pendant du JwtAuthenticationFilter côté back.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(AuthService).getToken();

  // Pas connecté, ou requête vers un autre site : on n'envoie surtout pas le token.
  if (!token || !req.url.startsWith(API_BASE_URL)) {
    return next(req);
  }

  // Une requête HTTP ne se modifie pas : on en fait une copie avec le header en plus.
  const authReq = req.clone({
    setHeaders: { Authorization: `Bearer ${token}` },
  });
  return next(authReq);
};
