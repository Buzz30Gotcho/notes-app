package com.example.notes.note;

import com.example.notes.auth.InvalidCredentialsException;
import com.example.notes.auth.User;
import com.example.notes.auth.UserRepository;
import com.example.notes.category.Category;
import com.example.notes.category.CategoryRepository;
import com.example.notes.common.BadRequestException;
import com.example.notes.common.NotFoundException;
import com.example.notes.note.dto.NoteRequest;
import com.example.notes.note.dto.NoteResponse;
import com.example.notes.note.dto.NoteUpdateRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Logique métier des notes. Règle d'or : on ne lit, ne modifie et ne supprime
 * QUE les notes de l'utilisateur connecté (userId du token). La note d'un autre
 * utilisateur est traitée comme inexistante -> 404.
 */
@Service
public class NoteService {

    /** Statut donné à une note créée sans statut (le contrat ne l'impose pas). */
    private static final NoteStatus DEFAULT_STATUS = NoteStatus.active;

    private final NoteRepository noteRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public NoteService(
            NoteRepository noteRepository, CategoryRepository categoryRepository, UserRepository userRepository) {
        this.noteRepository = noteRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    /** GET /notes : notes de l'utilisateur, filtres facultatifs (null = pas de filtre). */
    public List<NoteResponse> list(String userId, NoteStatus status, String categoryId, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("La date de début doit précéder la date de fin.");
        }
        return noteRepository.search(userId, status, categoryId, from, to).stream()
                .map(this::toResponse)
                .toList();
    }

    /** GET /notes/{id} */
    public NoteResponse get(String userId, String noteId) {
        return toResponse(findOwnedNote(userId, noteId));
    }

    /** POST /notes */
    public NoteResponse create(String userId, NoteRequest request) {
        User owner = userRepository.findById(userId).orElseThrow(() -> new InvalidCredentialsException());

        Note note = new Note(
                UUID.randomUUID().toString(),
                request.title().trim(),
                request.content(),
                request.date(),
                request.status() != null ? request.status() : DEFAULT_STATUS,
                owner,
                findOwnedCategory(userId, request.categoryId()));
        // On utilise l'objet RENVOYÉ par save() : l'id étant fourni par nous, JPA travaille
        // sur une copie, et c'est elle qui contient createdAt / updatedAt.
        return toResponse(noteRepository.save(note));
    }

    /** PATCH /notes/{id} : ne modifie que les champs envoyés. */
    public NoteResponse update(String userId, String noteId, NoteUpdateRequest request) {
        if (request.isEmpty()) {
            throw new BadRequestException("Aucun champ à modifier.");
        }
        Note note = findOwnedNote(userId, noteId);

        if (request.getTitle() != null) {
            note.setTitle(request.getTitle().trim());
        }
        if (request.getContent() != null) {
            note.setContent(request.getContent());
        }
        if (request.getStatus() != null) {
            note.setStatus(request.getStatus());
        }
        if (request.isDateSent()) {
            note.setDate(request.getDate()); // null = on retire la date
        }
        if (request.isCategoryIdSent()) {
            note.setCategory(findOwnedCategory(userId, request.getCategoryId())); // null = sans catégorie
        }
        // saveAndFlush : écrit tout de suite en base, ce qui déclenche @PreUpdate (updatedAt à jour).
        return toResponse(noteRepository.saveAndFlush(note));
    }

    /** DELETE /notes/{id} */
    public void delete(String userId, String noteId) {
        noteRepository.delete(findOwnedNote(userId, noteId));
    }

    private Note findOwnedNote(String userId, String noteId) {
        return noteRepository
                .findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new NotFoundException("Note introuvable"));
    }

    /** null si aucune catégorie demandée ; 404 si elle n'existe pas ou n'est pas à l'utilisateur. */
    private Category findOwnedCategory(String userId, String categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository
                .findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable"));
    }

    private NoteResponse toResponse(Note note) {
        String categoryId = note.getCategory() != null ? note.getCategory().getId() : null;
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getContent(),
                note.getDate(),
                note.getStatus(),
                categoryId,
                note.getCreatedAt(),
                note.getUpdatedAt());
    }
}
