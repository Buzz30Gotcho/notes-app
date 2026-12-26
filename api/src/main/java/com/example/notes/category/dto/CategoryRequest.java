package com.example.notes.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Corps des requêtes POST /categories et PUT /categories/{id}.
 * Correspond au schéma CategoryInput du contrat (openapi.yaml).
 * color est facultative : @Pattern laisse passer null, mais refuse toute
 * valeur qui n'est pas l'une des 6 couleurs de la palette.
 */
public record CategoryRequest(
        @NotBlank String name,
        @Pattern(regexp = "#EF4444|#F97316|#EAB308|#22C55E|#3B82F6|#8B5CF6", message = "Couleur non autorisée")
                String color) {}
