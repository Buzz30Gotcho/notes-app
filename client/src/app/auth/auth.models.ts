/**
 * Types partagés avec le contrat d'API (openapi.yaml, section Authentification).
 */

export interface RegisterRequest {
  /** Facultatif : pseudo, prénom, nom complet… ou rien. */
  displayName?: string;
  email: string;
  password: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface UserResponse {
  id: string;
  /** null si l'utilisateur ne l'a pas renseigné. */
  displayName: string | null;
  email: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  user: UserResponse;
}

/** Schéma Error du contrat. */
export interface ApiError {
  message: string;
}
