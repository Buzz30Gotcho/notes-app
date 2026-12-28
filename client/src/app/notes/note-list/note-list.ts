import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { ApiError } from '../../auth/auth.models';
import { Category, DEFAULT_CATEGORY_COLOR } from '../../categories/categories.models';
import { CategoriesService } from '../../categories/categories.service';
import {
  NOTE_STATUS_LABELS,
  Note,
  NoteFilters,
  NoteInput,
  NoteStatus,
  isOverdue,
} from '../notes.models';
import { NotesService } from '../notes.service';

/**
 * Page "Mes notes" :
 * - liste des notes (GET /notes) avec filtres statut / catégorie / période ;
 * - case "Fait" (PATCH status completed <-> active) ;
 * - création (POST /notes), dans un formulaire ouvert par le bouton « + Nouvelle note »,
 *   et suppression (DELETE /notes/{id}) ;
 * - clic sur une note : page de détail /notes/{id} pour la lire et la modifier.
 */
@Component({
  selector: 'app-note-list',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './note-list.html',
  styleUrl: './note-list.css',
})
export class NoteList implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly notesService = inject(NotesService);
  private readonly categoriesService = inject(CategoriesService);

  /** Pour le HTML : statut technique -> libellé français, et la liste des statuts pour les menus. */
  protected readonly statusLabels = NOTE_STATUS_LABELS;
  protected readonly statuses = Object.keys(NOTE_STATUS_LABELS) as NoteStatus[];
  protected readonly defaultColor = DEFAULT_CATEGORY_COLOR;
  /** Badge « En retard » : date passée et note pas finie. */
  protected readonly isOverdue = isOverdue;

  protected readonly notes = signal<Note[]>([]);
  protected readonly categories = signal<Category[]>([]);
  protected readonly loadError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly formError = signal<string | null>(null);
  protected readonly saving = signal(false);
  /** Formulaire de création ouvert ou fermé (fermé par défaut : la liste prend toute la place). */
  protected readonly showForm = signal(false);

  /**
   * Dictionnaire id -> catégorie, recalculé automatiquement quand la liste change.
   * Une note ne contient que categoryId : on retrouve ainsi son nom et sa couleur.
   */
  private readonly categoriesById = computed(
    () => new Map(this.categories().map((category) => [category.id, category])),
  );

  /** Formulaire de création. Valeurs vides '' = champ facultatif non rempli. */
  protected readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.pattern(/\S/)]],
    content: [''],
    date: [''],
    categoryId: [''],
    status: ['active' as NoteStatus],
  });

  /** Filtres de la liste : '' = pas de filtre. */
  protected readonly filters = this.fb.nonNullable.group({
    status: [''],
    categoryId: [''],
    from: [''],
    to: [''],
  });

  constructor() {
    // Dès qu'un filtre change, on recharge la liste (takeUntilDestroyed : arrêt automatique
    // de l'écoute quand on quitte la page, pour ne pas laisser tourner d'abonnement inutile).
    this.filters.valueChanges.pipe(takeUntilDestroyed()).subscribe(() => this.loadNotes());
  }

  ngOnInit(): void {
    this.loadNotes();
    this.categoriesService.getCategories().subscribe({
      next: (categories) => this.categories.set(categories),
      // Pas bloquant : les notes s'affichent quand même, sans nom de catégorie.
      error: () => this.categories.set([]),
    });
  }

  /** (Re)charge les notes avec les filtres actuels. */
  protected loadNotes(): void {
    this.loadError.set(null);
    const { status, categoryId, from, to } = this.filters.getRawValue();
    const filters: NoteFilters = {
      status: (status || undefined) as NoteStatus | undefined,
      categoryId,
      from,
      to,
    };

    this.notesService.getNotes(filters).subscribe({
      next: (notes) => this.notes.set(notes),
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiError | null;
        this.loadError.set(
          err.status === 400
            ? (apiError?.message ?? 'Filtres invalides.')
            : 'Impossible de charger vos notes.',
        );
      },
    });
  }

  protected resetFilters(): void {
    this.filters.reset(); // déclenche valueChanges -> rechargement
  }

  /** Catégorie d'une note, ou undefined si elle n'en a pas. */
  protected categoryOf(note: Note): Category | undefined {
    return note.categoryId ? this.categoriesById().get(note.categoryId) : undefined;
  }

  /** Bouton « + Nouvelle note » : ouvre le formulaire. */
  protected openForm(): void {
    this.showForm.set(true);
  }

  /** Bouton « Annuler » : ferme et vide le formulaire. */
  protected closeForm(): void {
    this.showForm.set(false);
    this.formError.set(null);
    this.form.reset();
  }

  /** Création : on n'envoie que les champs facultatifs remplis (le back met "active" par défaut). */
  protected submit(): void {
    this.formError.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { title, content, date, categoryId, status } = this.form.getRawValue();
    const input: NoteInput = { title: title.trim(), content, status };
    if (date) {
      input.date = date;
    }
    if (categoryId) {
      input.categoryId = categoryId;
    }

    this.saving.set(true);
    this.notesService.createNote(input).subscribe({
      next: () => {
        this.saving.set(false);
        this.closeForm();
        this.loadNotes(); // recharge en respectant les filtres actifs
      },
      error: (err: HttpErrorResponse) => {
        this.saving.set(false);
        const apiError = err.error as ApiError | null;
        this.formError.set(
          err.status === 400 || err.status === 404
            ? (apiError?.message ?? 'Les données envoyées sont invalides.')
            : 'Une erreur est survenue. Réessayez plus tard.',
        );
      },
    });
  }

  /** Case "Fait" : cochée -> completed, décochée -> active. */
  protected toggleDone(note: Note): void {
    this.actionError.set(null);
    const status: NoteStatus = note.status === 'completed' ? 'active' : 'completed';

    this.notesService.updateNote(note.id, { status }).subscribe({
      // On remplace l'ancienne note par celle renvoyée par l'API.
      next: (updated) =>
        this.notes.update((list) => list.map((n) => (n.id === updated.id ? updated : n))),
      error: () => this.actionError.set('Impossible de modifier la note. Réessayez.'),
    });
  }

  /** Suppression, après confirmation. */
  protected remove(note: Note): void {
    if (!confirm(`Supprimer la note « ${note.title} » ?`)) {
      return;
    }
    this.actionError.set(null);

    this.notesService.deleteNote(note.id).subscribe({
      next: () => this.notes.update((list) => list.filter((n) => n.id !== note.id)),
      error: () => this.actionError.set('Impossible de supprimer la note. Réessayez.'),
    });
  }
}
