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

/** Le JWT n'est pas dans le corps : l'API le pose dans le cookie HttpOnly access_token. */
export interface AuthResponse {
  user: UserResponse;
}

/**
 * Statut 0 = aucune réponse du serveur (API éteinte, mauvaise URL, CORS…).
 * Message commun aux formulaires.
 */
export const SERVER_UNREACHABLE =
  "Impossible de joindre le serveur. Vérifiez que l'API est démarrée puis réessayez.";

/** Schéma Error du contrat. */
export interface ApiError {
  message: string;
}

export interface UpdateProfileRequest {
  displayName: string | null;
}
