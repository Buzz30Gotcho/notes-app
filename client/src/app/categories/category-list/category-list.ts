import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { ApiError } from '../../auth/auth.models';
import {
  CATEGORY_COLORS,
  Category,
  CategoryInput,
  DEFAULT_CATEGORY_COLOR,
} from '../categories.models';
import { CategoriesService } from '../categories.service';

/**
 * US03 — Catégoriser mes notes par thèmes.
 * Affiche les catégories de l'utilisateur (GET /categories), permet d'en créer
 * une nouvelle avec une couleur de la palette du contrat (POST /categories),
 * de la modifier (PUT) ou de la supprimer (DELETE).
 * Le même formulaire sert à créer et à modifier : editingId dit lequel des deux.
 */
@Component({
  selector: 'app-category-list',
  imports: [ReactiveFormsModule],
  templateUrl: './category-list.html',
  styleUrl: './category-list.css',
})
export class CategoryList implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly categoriesService = inject(CategoriesService);

  protected readonly colors = CATEGORY_COLORS;
  protected readonly defaultColor = DEFAULT_CATEGORY_COLOR;

  protected readonly categories = signal<Category[]>([]);
  protected readonly loadError = signal<string | null>(null);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly saving = signal(false);
  /** id de la catégorie en cours de modification, null = mode création. */
  protected readonly editingId = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    // Validators.pattern(/\S/) refuse un nom composé uniquement d'espaces.
    name: ['', [Validators.required, Validators.pattern(/\S/)]],
    color: [''],
  });

  ngOnInit(): void {
    this.categoriesService.getCategories().subscribe({
      next: (categories) => this.categories.set(categories),
      error: () => this.loadError.set('Impossible de charger vos catégories.'),
    });
  }

  /** Clic sur une pastille : la sélectionne, ou la désélectionne si elle l'était déjà. */
  protected selectColor(value: string): void {
    const current = this.form.controls.color.value;
    this.form.controls.color.setValue(current === value ? '' : value);
  }

  /** Bouton « Modifier » : remplit le formulaire avec la catégorie choisie. */
  protected startEdit(category: Category): void {
    this.errorMessage.set(null);
    this.editingId.set(category.id);
    this.form.setValue({ name: category.name, color: category.color ?? '' });
  }

  /** Bouton « Annuler » : revient en mode création. */
  protected cancelEdit(): void {
    this.editingId.set(null);
    this.errorMessage.set(null);
    this.form.reset();
  }

  /** Bouton « Supprimer » : demande confirmation, puis supprime. */
  protected remove(category: Category): void {
    const confirmed = window.confirm(
      `Supprimer la catégorie « ${category.name} » ? Ses notes seront gardées, sans catégorie.`,
    );
    if (!confirmed) {
      return;
    }
    this.errorMessage.set(null);
    this.categoriesService.deleteCategory(category.id).subscribe({
      next: () => {
        this.categories.update((list) => list.filter((c) => c.id !== category.id));
        if (this.editingId() === category.id) {
          this.cancelEdit();
        }
      },
      error: (err: HttpErrorResponse) => this.errorMessage.set(this.messageFor(err)),
    });
  }

  protected submit(): void {
    this.errorMessage.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { name, color } = this.form.getRawValue();
    // color est facultatif dans le contrat : on ne l'envoie que s'il est choisi.
    const input: CategoryInput = color ? { name: name.trim(), color } : { name: name.trim() };

    const editingId = this.editingId();
    const request = editingId
      ? this.categoriesService.updateCategory(editingId, input)
      : this.categoriesService.createCategory(input);

    this.saving.set(true);
    request.subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.categories.update((list) =>
          editingId ? list.map((c) => (c.id === saved.id ? saved : c)) : [...list, saved],
        );
        this.editingId.set(null);
        this.form.reset();
      },
      error: (err: HttpErrorResponse) => {
        this.saving.set(false);
        this.errorMessage.set(this.messageFor(err));
      },
    });
  }

  /** Message à afficher selon l'erreur renvoyée par l'API. */
  private messageFor(err: HttpErrorResponse): string {
    const apiError = err.error as ApiError | null;
    if (err.status === 400) {
      return apiError?.message ?? 'Les données envoyées sont invalides.';
    }
    if (err.status === 404) {
      return "Cette catégorie n'existe plus. Rechargez la page.";
    }
    return 'Une erreur est survenue. Réessayez plus tard.';
  }
}
