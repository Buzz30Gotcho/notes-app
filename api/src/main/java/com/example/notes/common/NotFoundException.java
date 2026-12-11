package com.example.notes.common;

/**
 * Ressource introuvable -> 404.
 * Utilisée aussi quand la ressource existe mais appartient à un autre utilisateur :
 * on ne révèle pas son existence.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
