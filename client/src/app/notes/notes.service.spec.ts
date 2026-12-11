import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API_BASE_URL } from '../api.config';
import { NotesService } from './notes.service';

// notes.service.spec.ts vérifie les requêtes envoyées (URL, méthode, paramètres, contenu).

describe('NotesService', () => {
  let service: NotesService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(NotesService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should GET /notes without query params when there is no filter', () => {
    service.getNotes().subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes`);
    expect(req.request.method).toBe('GET');
    expect(req.request.params.keys()).toEqual([]);
    req.flush([]);
  });

  it('should send only the filled filters as query params', () => {
    service.getNotes({ status: 'active', categoryId: '', from: '2026-12-01' }).subscribe();

    const req = httpMock.expectOne((r) => r.url === `${API_BASE_URL}/notes`);
    expect(req.request.params.get('status')).toBe('active');
    expect(req.request.params.get('from')).toBe('2026-12-01');
    expect(req.request.params.has('categoryId')).toBe(false); // vide -> pas envoyé
    expect(req.request.params.has('to')).toBe(false);
    req.flush([]);
  });

  it('should GET /notes/{id}', () => {
    service.getNote('n1').subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes/n1`);
    expect(req.request.method).toBe('GET');
    req.flush({});
  });

  it('should POST /notes', () => {
    const input = { title: 'Footing', content: '10 km', date: '2026-12-12' };

    service.createNote(input).subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(input);
    req.flush({});
  });

  it('should PATCH /notes/{id} with only the changed fields', () => {
    service.updateNote('n1', { status: 'completed' }).subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes/n1`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ status: 'completed' });
    req.flush({});
  });

  it('should DELETE /notes/{id}', () => {
    service.deleteNote('n1').subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes/n1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
  });
});
