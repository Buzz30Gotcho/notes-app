package com.example.notes.category.dto;

/**
 * Catégorie renvoyée par l'API. Correspond au schéma Category du contrat (openapi.yaml).
 * color vaut null si l'utilisateur n'en a pas choisi.
 * Le propriétaire n'est pas renvoyé : le front n'en a pas besoin.
 */
public record CategoryResponse(
        String id,
        String name,
        String color) {
}
