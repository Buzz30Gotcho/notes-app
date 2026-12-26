package com.example.notes.note.dto;

import com.example.notes.note.NoteStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * Corps de la requête POST /notes (schéma NoteInput du contrat).
 * title et content sont obligatoires ; date, status et categoryId sont facultatifs.
 * Un status inconnu ou une date mal écrite fait échouer la lecture du JSON -> 400.
 */
public record NoteRequest(
        @NotBlank String title, @NotNull String content, LocalDate date, NoteStatus status, String categoryId) {}
