package com.example.notes.note;

/**
 * État d'avancement d'une note (schéma NoteStatus du contrat).
 * Un enum = une liste FERMÉE de valeurs : impossible d'avoir un statut "n'importe quoi".
 * Les noms sont en minuscules pour correspondre exactement au contrat ("active", ...) :
 * c'est cette valeur qui circule en JSON, dans l'URL (?status=active) et en base.
 */
public enum NoteStatus {
    draft,
    active,
    completed,
    archived
}
