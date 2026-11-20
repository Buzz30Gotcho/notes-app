package com.example.notes.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête POST /auth/register.
 * Correspond au schéma RegisterRequest du contrat (openapi.yaml).
 * displayName est facultatif : l'utilisateur n'a pas à donner son identité.
 */
public record RegisterRequest(
        @Size(max = 50) String displayName,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8) String password) {
}
