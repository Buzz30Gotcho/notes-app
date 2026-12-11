package com.example.notes.auth.dto;

/**
 * Réponse renvoyée après une inscription ou une connexion réussie.
 * Correspond au schéma AuthResponse du contrat (openapi.yaml).
 *
 * Le JWT n'est volontairement PAS dans le corps de la réponse : il est déposé dans un
 * cookie HttpOnly (voir AuthCookieService), que le JavaScript du front ne peut pas lire.
 */
public record AuthResponse(UserResponse user) {
}
