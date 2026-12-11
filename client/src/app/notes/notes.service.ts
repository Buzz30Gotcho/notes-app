import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_BASE_URL } from '../api.config';
import { Note, NoteFilters, NoteInput } from './notes.models';

/**
 * Appels à la partie Notes de l'API (contrat openapi.yaml, tag Notes).
 * Le token JWT est ajouté automatiquement par l'authInterceptor.
 */
@Injectable({ providedIn: 'root' })
export class NotesService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = API_BASE_URL;

  /** GET /notes — liste les notes, avec des filtres facultatifs (?status=...&from=...). */
  getNotes(filters: NoteFilters = {}): Observable<Note[]> {
    let params = new HttpParams();
    // On n'ajoute à l'URL que les filtres renseignés (sinon on enverrait "?categoryId=undefined").
    for (const [key, value] of Object.entries(filters)) {
      if (value) {
        params = params.set(key, value);
      }
    }
    return this.http.get<Note[]>(`${this.baseUrl}/notes`, { params });
  }

  /** GET /notes/{id} — une note précise. */
  getNote(id: string): Observable<Note> {
    return this.http.get<Note>(`${this.baseUrl}/notes/${id}`);
  }

  /** POST /notes — crée une note (statut "active" par défaut côté back). */
  createNote(input: NoteInput): Observable<Note> {
    return this.http.post<Note>(`${this.baseUrl}/notes`, input);
  }

  /**
   * PATCH /notes/{id} — modifie seulement les champs envoyés.
   * Partial<NoteInput> = NoteInput avec tous ses champs facultatifs.
   * Envoyer categoryId: null retire la catégorie ; ne pas l'envoyer n'y touche pas.
   */
  updateNote(id: string, changes: Partial<NoteInput>): Observable<Note> {
    return this.http.patch<Note>(`${this.baseUrl}/notes/${id}`, changes);
  }

  /** DELETE /notes/{id} — supprime la note (204, aucune donnée en retour). */
  deleteNote(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/notes/${id}`);
  }
}
