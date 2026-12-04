package com.example.notes.auth;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Adresse e-mail ou mot de passe invalide");
    }
}
