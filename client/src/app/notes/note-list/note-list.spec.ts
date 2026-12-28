import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { API_BASE_URL } from '../../api.config';
import { Note } from '../notes.models';
import { NoteList } from './note-list';

/** Fabrique une note de test, en ne précisant que ce qui change. */
function makeNote(overrides: Partial<Note> = {}): Note {
  return {
    id: 'n1',
    title: 'Footing',
    content: '10 km',
    date: null,
    status: 'active',
    categoryId: null,
    createdAt: '2026-12-11T10:00:00Z',
    updatedAt: '2026-12-11T10:00:00Z',
    ...overrides,
  };
}

describe('NoteList', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [NoteList],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  /** Crée la page et répond aux 2 requêtes de chargement (notes + catégories). */
  function createWith(notes: Note[], categories: unknown[] = []) {
    const fixture = TestBed.createComponent(NoteList);
    fixture.detectChanges(); // ngOnInit

    httpMock.expectOne(`${API_BASE_URL}/notes`).flush(notes);
    httpMock.expectOne(`${API_BASE_URL}/categories`).flush(categories);
    fixture.detectChanges();
    return fixture;
  }

  it('should show the notes with their status in French', () => {
    const fixture = createWith([
      makeNote({ id: 'n1', title: 'Footing', status: 'active' }),
      makeNote({ id: 'n2', title: 'Courses', status: 'completed' }),
    ]);

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Footing');
    expect(text).toContain('Courses');
    expect(text).toContain('En cours');
    expect(text).toContain('Terminée');
    expect(text).not.toContain('completed'); // la valeur technique n'est jamais affichée
  });

  it('should show the date and the category of a note', () => {
    const fixture = createWith(
      [makeNote({ date: '2026-12-12', categoryId: 'c1' })],
      [{ id: 'c1', name: 'Sport', color: '#22C55E' }],
    );

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('12/12/2026');
    expect(text).toContain('Sport');
  });

  it('should show « En retard » only on unfinished notes with a past date', () => {
    const fixture = createWith([
      makeNote({ id: 'n1', title: 'Vieille', date: '2000-01-01', status: 'active' }),
      makeNote({ id: 'n2', title: 'Faite', date: '2000-01-01', status: 'completed' }),
      makeNote({ id: 'n3', title: 'Future', date: '2999-01-01', status: 'active' }),
    ]);

    const badges = fixture.nativeElement.querySelectorAll('.status-overdue');
    expect(badges.length).toBe(1);
    expect(badges[0].closest('.note').textContent).toContain('Vieille');
  });

  it('should show a message when there is no note', () => {
    const fixture = createWith([]);

    expect(fixture.nativeElement.textContent).toContain('Aucune note pour le moment.');
  });

  it('should show an error when the notes cannot be loaded', () => {
    const fixture = TestBed.createComponent(NoteList);
    fixture.detectChanges();

    httpMock
      .expectOne(`${API_BASE_URL}/notes`)
      .flush(null, { status: 500, statusText: 'Server Error' });
    httpMock.expectOne(`${API_BASE_URL}/categories`).flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Impossible de charger vos notes.');
  });

  it('should mark a note as completed when the box is checked', () => {
    const fixture = createWith([makeNote({ id: 'n1', status: 'active' })]);

    fixture.nativeElement.querySelector('input[type="checkbox"]').click();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes/n1`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ status: 'completed' });
    req.flush(makeNote({ id: 'n1', status: 'completed' }));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Terminée');
    expect(fixture.nativeElement.querySelector('.note').classList).toContain('done');
  });

  it('should put a completed note back to active when the box is unchecked', () => {
    const fixture = createWith([makeNote({ id: 'n1', status: 'completed' })]);

    fixture.nativeElement.querySelector('input[type="checkbox"]').click();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes/n1`);
    expect(req.request.body).toEqual({ status: 'active' });
    req.flush(makeNote({ id: 'n1', status: 'active' }));
  });

  // ---------- Création ----------

  /** Clique sur « + Nouvelle note » pour ouvrir le formulaire. */
  function openForm(fixture: ReturnType<typeof createWith>) {
    fixture.nativeElement.querySelector('.new-note').click();
    fixture.detectChanges();
  }

  it('should hide the creation form until « + Nouvelle note » is clicked', () => {
    const fixture = createWith([]);
    expect(fixture.nativeElement.querySelector('.create-form')).toBeNull();

    openForm(fixture);

    expect(fixture.nativeElement.querySelector('.create-form')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.new-note')).toBeNull();
  });

  it('should close and empty the form when clicking « Annuler »', () => {
    const fixture = createWith([]);
    const component = fixture.componentInstance as any;
    openForm(fixture);
    component.form.controls.title.setValue('Brouillon');

    fixture.nativeElement.querySelector('.cancel').click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.create-form')).toBeNull();
    expect(component.form.controls.title.value).toBe('');
  });

  it('should create a note with only the filled fields, then reload the list', () => {
    const fixture = createWith([], [{ id: 'c1', name: 'Sport' }]);
    const component = fixture.componentInstance as any; // accès au formulaire (protected)
    openForm(fixture);

    component.form.setValue({
      title: ' Footing ',
      content: '10 km',
      date: '2026-12-12',
      categoryId: '',
      status: 'draft',
    });
    component.submit();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes`);
    expect(req.request.method).toBe('POST');
    // Titre nettoyé, pas de categoryId (vide), pas de status (le back met "active")
    expect(req.request.body).toEqual({
      title: 'Footing',
      content: '10 km',
      date: '2026-12-12',
      status: 'draft',
    });
    req.flush(makeNote());

    // La liste est rechargée
    httpMock
      .expectOne((r) => r.method === 'GET' && r.url === `${API_BASE_URL}/notes`)
      .flush([makeNote()]);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Footing');
    // Le formulaire se referme après la création.
    expect(fixture.nativeElement.querySelector('.create-form')).toBeNull();
  });

  it('should not call the API when the title is empty', () => {
    const fixture = createWith([]);
    const component = fixture.componentInstance as any;
    openForm(fixture);

    component.form.setValue({
      title: '   ',
      content: '',
      date: '',
      categoryId: '',
      status: 'active',
    });
    component.submit();
    fixture.detectChanges();

    httpMock.expectNone((r) => r.method === 'POST');
    expect(fixture.nativeElement.textContent).toContain('Le titre est obligatoire.');
  });

  it('should show the API message when the category is not found (404)', () => {
    const fixture = createWith([]);
    const component = fixture.componentInstance as any;
    openForm(fixture);

    component.form.setValue({
      title: 'Footing',
      content: '',
      date: '',
      categoryId: 'c-inconnue',
      status: 'active',
    });
    component.submit();

    httpMock
      .expectOne((r) => r.method === 'POST')
      .flush({ message: 'Catégorie introuvable' }, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Catégorie introuvable');
  });

  // ---------- Filtres ----------

  it('should reload the notes with the chosen filters', () => {
    const fixture = createWith([makeNote()]);
    const component = fixture.componentInstance as any;

    component.filters.patchValue({ status: 'completed', from: '2026-12-01' });

    const req = httpMock.expectOne((r) => r.url === `${API_BASE_URL}/notes`);
    expect(req.request.params.get('status')).toBe('completed');
    expect(req.request.params.get('from')).toBe('2026-12-01');
    expect(req.request.params.has('categoryId')).toBe(false);
    req.flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Aucune note pour le moment.');
  });

  it('should show the API message when the filters are invalid (400)', () => {
    const fixture = createWith([makeNote()]);
    const component = fixture.componentInstance as any;

    component.filters.patchValue({ from: '2026-12-31', to: '2026-01-01' });

    httpMock
      .expectOne((r) => r.url === `${API_BASE_URL}/notes`)
      .flush(
        { message: 'La date de début doit précéder la date de fin.' },
        { status: 400, statusText: 'Bad Request' },
      );
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(
      'La date de début doit précéder la date de fin.',
    );
  });

  // ---------- Suppression ----------

  it('should delete a note after confirmation', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const fixture = createWith([makeNote({ id: 'n1', title: 'Footing' })]);

    fixture.nativeElement.querySelector('button.delete').click();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes/n1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).not.toContain('Footing');
  });

  it('should not delete when the user cancels', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    const fixture = createWith([makeNote({ id: 'n1' })]);

    fixture.nativeElement.querySelector('button.delete').click();

    httpMock.expectNone((r) => r.method === 'DELETE');
  });
});
