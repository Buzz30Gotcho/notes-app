import { HttpClient, HttpContext, HttpContextToken } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, map, of, tap } from 'rxjs';

import { API_BASE_URL } from '../api.config';
import {
  AuthResponse,
  LoginRequest,
  RegisterRequest,
  UpdateProfileRequest,
  UserResponse,
} from './auth.models';

/**
 * Marque une requête dont le 401 est NORMAL (simple vérification de session) :
 * l'interceptor ne redirige alors pas vers /login. Ex. : un visiteur sur la page d'accueil.
 */
export const SILENT_401 = new HttpContextToken<boolean>(() => false);

/**
 * Appels à la partie Authentification de l'API + état "qui est connecté".
 *
 * Le JWT est dans un cookie HttpOnly posé par l'API : le front ne peut PAS le lire
 * (c'est voulu, un script injecté par XSS ne peut pas le voler). Le front garde donc
 * seulement l'utilisateur connecté en mémoire, dans un signal.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = API_BASE_URL;

  /** Utilisateur connecté, ou null. Vide au rechargement de la page tant que /users/me n'a pas répondu. */
  readonly currentUser = signal<UserResponse | null>(null);

  /** Vrai si un utilisateur est connecté (utilisé par la navigation). */
  readonly isLoggedIn = computed(() => this.currentUser() !== null);

  /** POST /auth/register — crée un compte (l'API pose aussi le cookie : l'utilisateur est connecté). */
  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.baseUrl}/auth/register`, request)
      .pipe(tap((response) => this.currentUser.set(response.user)));
  }

  /** POST /auth/login — connecte un utilisateur existant (l'API pose le cookie access_token). */
  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.baseUrl}/auth/login`, request)
      .pipe(tap((response) => this.currentUser.set(response.user)));
  }

  /** GET /users/me — profil de l'utilisateur connecté (le cookie est envoyé par le navigateur). */
  me(): Observable<UserResponse> {
    return this.http
      .get<UserResponse>(`${this.baseUrl}/users/me`)
      .pipe(tap((user) => this.currentUser.set(user)));
  }

  updateProfile(input: UpdateProfileRequest): Observable<UserResponse> {
    return this.http
      .patch<UserResponse>(`${this.baseUrl}/users/me`, input)
      .pipe(tap((user) => this.currentUser.set(user)));
  }

  /**
   * Vérifie si une session existe (utilisé par le guard).
   * Après un rechargement de page, le signal est vide : on demande alors à l'API
   * si le cookie est toujours valide.
   */
  checkSession(): Observable<boolean> {
    if (this.isLoggedIn()) {
      return of(true);
    }
    return this.http
      .get<UserResponse>(`${this.baseUrl}/users/me`, {
        context: new HttpContext().set(SILENT_401, true),
      })
      .pipe(
        tap((user) => this.currentUser.set(user)),
        map(() => true),
        catchError(() => of(false)),
      );
  }

  /** POST /auth/logout — l'API supprime le cookie. On oublie l'utilisateur même si l'appel échoue. */
  logout(): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/auth/logout`, null).pipe(
      catchError(() => of(undefined)),
      tap(() => this.clearSession()),
    );
  }

  /** Oublie l'utilisateur côté front (ex. : l'API a répondu 401, le cookie a expiré). */
  clearSession(): void {
    this.currentUser.set(null);
  }
}
