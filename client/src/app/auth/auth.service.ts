import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_BASE_URL } from '../api.config';
import { AuthResponse, LoginRequest, RegisterRequest, UserResponse } from './auth.models';

/**
 * Appels à la partie Authentification de l'API.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = API_BASE_URL;
  private readonly tokenKey = 'accessToken';

  /** POST /auth/register — crée un compte. */
  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/auth/register`, request);
  }

  /** POST /auth/login — connecte un utilisateur existant. */
  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/auth/login`, request);
  }

  /** GET /users/me — profil de l'utilisateur connecté (le token est ajouté par l'interceptor). */
  me(): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${this.baseUrl}/users/me`);
  }

  /** Garde le token dans le navigateur (survit au rechargement de la page). */
  saveToken(token: string): void {
    localStorage.setItem(this.tokenKey, token);
  }

  /** Renvoie le token, ou null si personne n'est connecté. */
  getToken(): string | null {
    return localStorage.getItem(this.tokenKey);
  }

  /** Vrai si un token est enregistré (utilisé par le guard des pages protégées). */
  isLoggedIn(): boolean {
    return this.getToken() !== null;
  }

  /** Déconnexion : on oublie le token. */
  logout(): void {
    localStorage.removeItem(this.tokenKey);
  }
}
