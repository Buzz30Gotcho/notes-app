package com.example.notes.note;

import java.time.Instant;
import java.time.LocalDate;

import com.example.notes.auth.User;
import com.example.notes.category.Category;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Note (tâche) d'un utilisateur, éventuellement rangée dans une de ses catégories.
 */
@Entity
@Table(name = "notes")
public class Note {

    @Id
    private String id;

    @Column(nullable = false)
    private String title;

    /** TEXT : pas de limite de 255 caractères comme un varchar classique. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** Date associée à la note (facultative). "date" est un mot réservé en SQL, d'où note_date. */
    @Column(name = "note_date")
    private LocalDate date;

    /** Stocké en texte ("active"...) plutôt qu'en numéro : lisible et robuste. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NoteStatus status;

    /** Propriétaire : clé étrangère notes.user_id -> users.id (obligatoire). */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    /** Catégorie : clé étrangère notes.category_id -> categories.id (facultative). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public Note() {
    }

    public Note(String id, String title, String content, LocalDate date, NoteStatus status,
            User user, Category category) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.date = date;
        this.status = status;
        this.user = user;
        this.category = category;
    }

    /** Appelé automatiquement par JPA juste avant le premier enregistrement. */
    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    /** Appelé automatiquement par JPA juste avant chaque modification. */
    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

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

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public NoteStatus getStatus() {
        return status;
    }

    public void setStatus(NoteStatus status) {
        this.status = status;
    }

    public User getUser() {
        return user;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
