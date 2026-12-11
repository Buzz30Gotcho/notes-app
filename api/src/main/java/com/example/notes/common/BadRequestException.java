package com.example.notes.common;

/**
 * Requête incohérente que les annotations de validation ne peuvent pas détecter
 * (ex. filtre "from" après "to", PATCH sans aucun champ) -> 400.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
