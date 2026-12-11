package com.example.notes.note.dto;

import java.time.Instant;
import java.time.LocalDate;

import com.example.notes.note.NoteStatus;

/**
 * Note renvoyée par l'API (schéma Note du contrat).
 * date et categoryId valent null s'ils ne sont pas renseignés.
 */
public record NoteResponse(
        String id,
        String title,
        String content,
        LocalDate date,
        NoteStatus status,
        String categoryId,
        Instant createdAt,
        Instant updatedAt) {
}
