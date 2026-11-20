package com.example.notes.auth.dto;

/**
 * Représentation publique d'un utilisateur (sans mot de passe).
 * Correspond au schéma User du contrat (openapi.yaml).
 * displayName vaut null si l'utilisateur ne l'a pas renseigné.
 */
public record UserResponse(
        String id,
        String displayName,
        String email) {
}
