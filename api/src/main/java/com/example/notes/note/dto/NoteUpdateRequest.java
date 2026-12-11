package com.example.notes.note.dto;

import java.time.LocalDate;

import com.example.notes.note.NoteStatus;

import jakarta.validation.constraints.Pattern;

/**
 * Corps de la requête PATCH /notes/{id} (schéma NoteUpdate du contrat) : modification PARTIELLE,
 * seuls les champs envoyés sont modifiés.
 *
 * Difficulté : pour date et categoryId, il faut distinguer
 *   - champ ABSENT du JSON        -> on ne touche à rien ;
 *   - champ envoyé à null         -> on l'efface (ex. retirer la catégorie).
 * Un record ne sait pas faire la différence (les deux donnent null). On utilise donc une classe :
 * Jackson n'appelle le setter QUE si le champ est présent dans le JSON, même avec null.
 * Le setter retient donc "ce champ a été envoyé".
 */
public class NoteUpdateRequest {

    /** Si présent : au moins un caractère non blanc (null = absent, accepté). */
    @Pattern(regexp = "(?s).*\\S.*", message = "Le titre ne peut pas être vide")
    private String title;
    private String content;
    private NoteStatus status;

    private LocalDate date;
    private boolean dateSent;

    private String categoryId;
    private boolean categoryIdSent;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public NoteStatus getStatus() {
        return status;
    }

    public void setStatus(NoteStatus status) {
        this.status = status;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
        this.dateSent = true;
    }

    public boolean isDateSent() {
        return dateSent;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
        this.categoryIdSent = true;
    }

    public boolean isCategoryIdSent() {
        return categoryIdSent;
    }

    /** Le contrat exige au moins un champ (minProperties: 1). */
    public boolean isEmpty() {
        return title == null && content == null && status == null && !dateSent && !categoryIdSent;
    }
}
