package com.example.notes.note;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.notes.note.dto.NoteRequest;
import com.example.notes.note.dto.NoteResponse;
import com.example.notes.note.dto.NoteUpdateRequest;

import jakarta.validation.Valid;

/**
 * Endpoints des notes (servis sous /api/notes). Routes protégées : le userId vient du JWT.
 */
@RestController
@RequestMapping("/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    /** GET /notes?status=active&categoryId=...&from=2026-01-01&to=2026-12-31 (tous facultatifs). */
    @GetMapping
    public ResponseEntity<List<NoteResponse>> list(@AuthenticationPrincipal String userId,
            @RequestParam(required = false) NoteStatus status,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return ResponseEntity.ok(noteService.list(userId, status, categoryId, from, to));
    }

    @GetMapping("/{noteId}")
    public ResponseEntity<NoteResponse> get(@AuthenticationPrincipal String userId,
            @PathVariable String noteId) {
        return ResponseEntity.ok(noteService.get(userId, noteId));
    }

    @PostMapping
    public ResponseEntity<NoteResponse> create(@AuthenticationPrincipal String userId,
            @Valid @RequestBody NoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(noteService.create(userId, request));
    }

    @PatchMapping("/{noteId}")
    public ResponseEntity<NoteResponse> update(@AuthenticationPrincipal String userId,
            @PathVariable String noteId,
            @Valid @RequestBody NoteUpdateRequest request) {
        return ResponseEntity.ok(noteService.update(userId, noteId, request));
    }

    /** 204 No Content : supprimé, rien à renvoyer. */
    @DeleteMapping("/{noteId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal String userId,
            @PathVariable String noteId) {
        noteService.delete(userId, noteId);
        return ResponseEntity.noContent().build();
    }
}
