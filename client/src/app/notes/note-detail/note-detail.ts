import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { ApiError } from '../../auth/auth.models';
import { Category, DEFAULT_CATEGORY_COLOR } from '../../categories/categories.models';
import { CategoriesService } from '../../categories/categories.service';
import { NOTE_STATUS_LABELS, Note, NoteStatus, isOverdue } from '../notes.models';
import { NotesService } from '../notes.service';

/**
 * Page /notes/:id : lire une note en entier (GET /notes/{id}),
 * la modifier (PATCH /notes/{id}) ou la supprimer (DELETE /notes/{id}).
 * Deux modes sur la même page : lecture, puis édition après clic sur « Modifier ».
 */
@Component({
  selector: 'app-note-detail',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './note-detail.html',
  styleUrl: './note-detail.css',
})
export class NoteDetail implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly notesService = inject(NotesService);
  private readonly categoriesService = inject(CategoriesService);

  protected readonly statusLabels = NOTE_STATUS_LABELS;
  /** Badge « En retard » : date passée et note pas finie. */
  protected readonly isOverdue = isOverdue;
  protected readonly statuses = Object.keys(NOTE_STATUS_LABELS) as NoteStatus[];
  protected readonly defaultColor = DEFAULT_CATEGORY_COLOR;

  protected readonly note = signal<Note | null>(null);
  protected readonly categories = signal<Category[]>([]);
  /** Erreur bloquante au chargement (note introuvable, serveur injoignable…). */
  protected readonly loadError = signal<string | null>(null);
  /** Erreur d'une action (enregistrer, supprimer) : la note reste affichée. */
  protected readonly actionError = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly editing = signal(false);
  protected readonly saving = signal(false);

  /** Catégorie de la note affichée, ou undefined si elle n'en a pas. */
  protected readonly category = computed(() => {
    const categoryId = this.note()?.categoryId;
    return categoryId ? this.categories().find((c) => c.id === categoryId) : undefined;
  });

  /** Formulaire d'édition. '' = champ facultatif vide (envoyé comme null à l'API). */
  protected readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.pattern(/\S/)]],
    content: [''],
    status: ['active' as NoteStatus],
    date: [''],
    categoryId: [''],
  });

  /** L'id vient de l'URL : /notes/<id>. */
  private readonly noteId = this.route.snapshot.paramMap.get('id') ?? '';

  ngOnInit(): void {
    this.notesService.getNote(this.noteId).subscribe({
      next: (note) => this.note.set(note),
      error: (err: HttpErrorResponse) =>
        this.loadError.set(
          err.status === 404
            ? "Cette note n'existe pas ou a été supprimée."
            : 'Impossible de charger la note. Réessayez plus tard.',
        ),
    });
    this.categoriesService.getCategories().subscribe({
      next: (categories) => this.categories.set(categories),
      // Pas bloquant : la note s'affiche quand même, sans nom de catégorie.
      error: () => this.categories.set([]),
    });
  }

  /** Passe en mode édition, formulaire pré-rempli avec la note actuelle. */
  protected startEdit(): void {
    const note = this.note();
    if (!note) {
      return;
    }
    this.actionError.set(null);
    this.successMessage.set(null);
    this.form.setValue({
      title: note.title,
      content: note.content,
      status: note.status,
      date: note.date ?? '',
      categoryId: note.categoryId ?? '',
    });
    this.editing.set(true);
  }

  protected cancelEdit(): void {
    this.editing.set(false);
    this.actionError.set(null);
  }

  /** Enregistre : on envoie tous les champs (null = date ou catégorie retirée). */
  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { title, content, status, date, categoryId } = this.form.getRawValue();

    this.saving.set(true);
    this.actionError.set(null);
    this.notesService
      .updateNote(this.noteId, {
        title: title.trim(),
        content,
        status,
        date: date || null,
        categoryId: categoryId || null,
      })
      .subscribe({
        next: (updated) => {
          this.saving.set(false);
          this.note.set(updated);
          this.editing.set(false);
          this.successMessage.set('Modifications enregistrées.');
        },
        error: (err: HttpErrorResponse) => {
          this.saving.set(false);
          const apiError = err.error as ApiError | null;
          this.actionError.set(
            err.status === 400 || err.status === 404
              ? (apiError?.message ?? 'Les données envoyées sont invalides.')
              : 'Une erreur est survenue. Réessayez plus tard.',
          );
        },
      });
  }

  /** Supprime après confirmation, puis revient à la liste. */
  protected remove(): void {
    const note = this.note();
    if (!note || !window.confirm(`Supprimer la note « ${note.title} » ?`)) {
      return;
    }
    this.actionError.set(null);
    this.notesService.deleteNote(note.id).subscribe({
      next: () => this.router.navigateByUrl('/notes'),
      error: () => this.actionError.set('Impossible de supprimer la note. Réessayez.'),
    });
  }
}
