import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API_BASE_URL } from '../../api.config';
import { CategoryList } from './category-list';

describe('CategoryList (US03 - Catégoriser mes notes)', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CategoryList],
      // Le faux serveur : aucune requête ne part vers le vrai back.
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should display the categories returned by GET /categories', () => {
    const fixture = TestBed.createComponent(CategoryList);
    fixture.detectChanges(); // ouvre l'écran → envoie le GET

    const req = httpMock.expectOne(`${API_BASE_URL}/categories`);
    expect(req.request.method).toBe('GET');
    req.flush([
      { id: '1', name: 'Sport', color: '#3B82F6' },
      { id: '2', name: 'Travail' },
    ]);
    fixture.detectChanges(); // met à jour le HTML

    expect(fixture.nativeElement.textContent).toContain('Sport');
    expect(fixture.nativeElement.textContent).toContain('Travail');
  });

  it('should display a message when there is no category', () => {
    const fixture = TestBed.createComponent(CategoryList);
    fixture.detectChanges();

    httpMock.expectOne(`${API_BASE_URL}/categories`).flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Aucune catégorie pour le moment.');
  });

  it('should propose the 6 colors of the contract', () => {
    const fixture = TestBed.createComponent(CategoryList);
    fixture.detectChanges();
    httpMock.expectOne(`${API_BASE_URL}/categories`).flush([]);
    fixture.detectChanges();

    const colorButtons = fixture.nativeElement.querySelectorAll('.color-option');
    expect(colorButtons.length).toBe(6);
  });

  it('should POST a new category and add it to the list', () => {
    const fixture = TestBed.createComponent(CategoryList);
    const component = fixture.componentInstance as any; // accès à form et submit (protected)
    fixture.detectChanges();
    httpMock.expectOne(`${API_BASE_URL}/categories`).flush([]);

    component.form.setValue({ name: 'Lecture', color: '#22C55E' });
    component.submit();

    const req = httpMock.expectOne(`${API_BASE_URL}/categories`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ name: 'Lecture', color: '#22C55E' });
    req.flush(
      { id: '3', name: 'Lecture', color: '#22C55E' },
      { status: 201, statusText: 'Created' },
    );
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Lecture');
  });

  it('should not call the API when the name is empty', () => {
    const fixture = TestBed.createComponent(CategoryList);
    const component = fixture.componentInstance as any;
    fixture.detectChanges();
    httpMock.expectOne(`${API_BASE_URL}/categories`).flush([]);

    component.form.setValue({ name: '', color: '' });
    component.submit();

    httpMock.expectNone(`${API_BASE_URL}/categories`);
  });

  /** Ouvre l'écran avec une catégorie « Sport » déjà chargée. */
  function openWithSport() {
    const fixture = TestBed.createComponent(CategoryList);
    const component = fixture.componentInstance as any;
    fixture.detectChanges();
    httpMock
      .expectOne(`${API_BASE_URL}/categories`)
      .flush([{ id: '1', name: 'Sport', color: '#3B82F6' }]);
    fixture.detectChanges();
    return { fixture, component };
  }

  it('should fill the form and PUT the category when editing', () => {
    const { fixture, component } = openWithSport();

    fixture.nativeElement.querySelector('.edit').click();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Modifier la catégorie');
    expect(component.form.getRawValue()).toEqual({ name: 'Sport', color: '#3B82F6' });

    component.form.setValue({ name: 'Danse', color: '' });
    component.submit();

    const req = httpMock.expectOne(`${API_BASE_URL}/categories/1`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ name: 'Danse' });
    req.flush({ id: '1', name: 'Danse' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Danse');
    expect(fixture.nativeElement.textContent).not.toContain('Sport');
    expect(fixture.nativeElement.textContent).toContain('Nouvelle catégorie');
  });

  it('should go back to creation mode when cancelling an edit', () => {
    const { fixture, component } = openWithSport();

    fixture.nativeElement.querySelector('.edit').click();
    fixture.detectChanges();
    fixture.nativeElement.querySelector('.cancel').click();
    fixture.detectChanges();

    expect(component.editingId()).toBeNull();
    expect(component.form.getRawValue()).toEqual({ name: '', color: '' });
  });

  it('should DELETE the category after confirmation and remove it from the list', () => {
    const { fixture } = openWithSport();
    vi.spyOn(window, 'confirm').mockReturnValue(true);

    fixture.nativeElement.querySelector('.delete').click();

    const req = httpMock.expectOne(`${API_BASE_URL}/categories/1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).not.toContain('Sport');
    expect(fixture.nativeElement.textContent).toContain('Aucune catégorie pour le moment.');
  });

  it('should not call the API when the deletion is not confirmed', () => {
    const { fixture } = openWithSport();
    vi.spyOn(window, 'confirm').mockReturnValue(false);

    fixture.nativeElement.querySelector('.delete').click();

    httpMock.expectNone(`${API_BASE_URL}/categories/1`);
    expect(fixture.nativeElement.textContent).toContain('Sport');
  });

  it('should show a message when the category no longer exists (404)', () => {
    const { fixture } = openWithSport();
    vi.spyOn(window, 'confirm').mockReturnValue(true);

    fixture.nativeElement.querySelector('.delete').click();
    httpMock
      .expectOne(`${API_BASE_URL}/categories/1`)
      .flush({ message: 'Catégorie introuvable' }, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain("Cette catégorie n'existe plus.");
  });
});
