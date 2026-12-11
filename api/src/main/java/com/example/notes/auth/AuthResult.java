package com.example.notes.auth;

import com.example.notes.auth.dto.UserResponse;

/**
 * Résultat interne d'une inscription ou d'une connexion : le JWT (qui ira dans le cookie)
 * et l'utilisateur (qui ira dans le corps de la réponse). Jamais renvoyé tel quel en JSON.
 */
public record AuthResult(String token, UserResponse user) {
}
