import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { API_BASE_URL } from '../../api.config';
import { Note } from '../notes.models';
import { NoteDetail } from './note-detail';

function makeNote(overrides: Partial<Note> = {}): Note {
  return {
    id: 'n1',
    title: 'Footing',
    content: 'Ligne 1\nLigne 2',
    date: '2026-12-20',
    status: 'active',
    categoryId: 'c1',
    createdAt: '2026-12-11T10:00:00Z',
    updatedAt: '2026-12-11T10:00:00Z',
    ...overrides,
  };
}

describe('NoteDetail', () => {
  let httpMock: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        // Un vrai routeur de test : la page lit l'id dans l'URL /notes/:id
        provideRouter([{ path: 'notes/:id', component: NoteDetail }]),
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => httpMock.verify());

  /** Ouvre /notes/n1 et répond aux 2 requêtes de chargement (note + catégories). */
  async function open(note: Note | null = makeNote()) {
    const component = (await harness.navigateByUrl('/notes/n1', NoteDetail)) as any;
    const noteReq = httpMock.expectOne(`${API_BASE_URL}/notes/n1`);
    if (note) {
      noteReq.flush(note);
    } else {
      noteReq.flush({ message: 'Note introuvable' }, { status: 404, statusText: 'Not Found' });
    }
    httpMock
      .expectOne(`${API_BASE_URL}/categories`)
      .flush([{ id: 'c1', name: 'Sport', color: '#22C55E' }]);
    harness.detectChanges();
    return { component, el: harness.routeNativeElement as HTMLElement };
  }

  it('should display the whole note with its category and status', async () => {
    const { el } = await open();

    expect(el.querySelector('h1')?.textContent).toContain('Footing');
    expect(el.querySelector('.body')?.textContent).toContain('Ligne 1\nLigne 2');
    expect(el.textContent).toContain('Sport');
    expect(el.textContent).toContain('En cours');
    expect(el.textContent).toContain('20/12/2026');
  });

  it('should show a message when the note does not exist (404)', async () => {
    const { el } = await open(null);

    expect(el.querySelector('.load-error')?.textContent).toContain("Cette note n'existe pas");
    expect(el.querySelector('.edit')).toBeNull();
  });

  it('should fill the form with the note when clicking « Modifier »', async () => {
    const { component, el } = await open();

    (el.querySelector('.edit') as HTMLButtonElement).click();
    harness.detectChanges();

    expect(el.querySelector('.edit-form')).not.toBeNull();
    expect(component.form.getRawValue()).toEqual({
      title: 'Footing',
      content: 'Ligne 1\nLigne 2',
      status: 'active',
      date: '2026-12-20',
      categoryId: 'c1',
    });
  });

  it('should PATCH every field and show the updated note', async () => {
    const { component, el } = await open();
    component.startEdit();
    component.form.setValue({
      title: '  Course  ',
      content: 'Nouveau contenu',
      status: 'completed',
      date: '',
      categoryId: '',
    });

    component.save();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes/n1`);
    expect(req.request.method).toBe('PATCH');
    // Champs vides -> null : la date et la catégorie sont retirées.
    expect(req.request.body).toEqual({
      title: 'Course',
      content: 'Nouveau contenu',
      status: 'completed',
      date: null,
      categoryId: null,
    });
    req.flush(
      makeNote({
        title: 'Course',
        content: 'Nouveau contenu',
        status: 'completed',
        date: null,
        categoryId: null,
      }),
    );
    harness.detectChanges();

    expect(el.querySelector('.edit-form')).toBeNull();
    expect(el.querySelector('h1')?.textContent).toContain('Course');
    expect(el.textContent).toContain('Terminée');
    expect(el.querySelector('.success')?.textContent).toContain('Modifications enregistrées.');
  });

  it('should not call the API when the title is empty', async () => {
    const { component } = await open();
    component.startEdit();
    component.form.controls.title.setValue('   ');

    component.save();

    httpMock.expectNone(`${API_BASE_URL}/notes/n1`);
  });

  it('should keep the form open and show the API message on error', async () => {
    const { component, el } = await open();
    component.startEdit();
    component.save();

    httpMock
      .expectOne(`${API_BASE_URL}/notes/n1`)
      .flush({ message: 'Catégorie introuvable' }, { status: 404, statusText: 'Not Found' });
    harness.detectChanges();

    expect(el.querySelector('.edit-form')).not.toBeNull();
    expect(el.querySelector('.action-error')?.textContent).toContain('Catégorie introuvable');
  });

  it('should go back to read mode when cancelling', async () => {
    const { el } = await open();
    (el.querySelector('.edit') as HTMLButtonElement).click();
    harness.detectChanges();

    (el.querySelector('.cancel') as HTMLButtonElement).click();
    harness.detectChanges();

    expect(el.querySelector('.edit-form')).toBeNull();
    expect(el.querySelector('h1')?.textContent).toContain('Footing');
  });

  it('should DELETE the note after confirmation and go back to /notes', async () => {
    const { el } = await open();
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);

    (el.querySelector('.delete') as HTMLButtonElement).click();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes/n1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });

    expect(navigate).toHaveBeenCalledWith('/notes');
  });

  it('should not delete when the user cancels the confirmation', async () => {
    const { el } = await open();
    vi.spyOn(window, 'confirm').mockReturnValue(false);

    (el.querySelector('.delete') as HTMLButtonElement).click();

    httpMock.expectNone(`${API_BASE_URL}/notes/n1`);
  });

  it('should display the note content as text, never as HTML (XSS)', async () => {
    const { el } = await open(makeNote({ content: '<img src=x onerror="alert(1)">' }));

    expect(el.querySelector('.body img')).toBeNull();
    expect(el.querySelector('.body')?.textContent).toContain('<img src=x onerror="alert(1)">');
  });
});
