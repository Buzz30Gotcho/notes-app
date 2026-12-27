import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { API_BASE_URL } from '../../api.config';
import { AuthService } from '../auth.service';
import { Profile } from './profile';

describe('Profile', () => {
  let httpMock: HttpTestingController;
  let navigate: ReturnType<typeof vi.spyOn>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Profile],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should load and show the current user', () => {
    const fixture = TestBed.createComponent(Profile);
    fixture.detectChanges(); // déclenche ngOnInit

    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ id: '1', displayName: 'Camille', email: 'camille@example.com' });
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Camille');
    expect(text).not.toContain('camille@example.com');
  });

  it('should show "Non renseigné" when there is no display name', () => {
    const fixture = TestBed.createComponent(Profile);
    fixture.detectChanges();

    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ id: '1', displayName: null, email: 'camille@example.com' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Non renseigné');
  });

  it('should log out and go to /login on 401', () => {
    const fixture = TestBed.createComponent(Profile);
    fixture.detectChanges();

    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ message: 'Authentification requise' }, { status: 401, statusText: 'Unauthorized' });

    expect(TestBed.inject(AuthService).isLoggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith('/login');
  });

  it('should log out when clicking the button', () => {
    const fixture = TestBed.createComponent(Profile);
    fixture.detectChanges();
    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ id: '1', displayName: 'Camille', email: 'camille@example.com' });
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.logout').click();
    httpMock
      .expectOne(`${API_BASE_URL}/auth/logout`)
      .flush(null, { status: 204, statusText: 'No Content' });

    expect(TestBed.inject(AuthService).isLoggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith('/login');
  });

  /** Crée la page, répond au GET /users/me avec « Camille » et clique sur « Modifier ». */
  function openEditForm() {
    const fixture = TestBed.createComponent(Profile);
    fixture.detectChanges();
    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ id: '1', displayName: 'Camille', email: 'camille@example.com' });
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.edit').click();
    fixture.detectChanges();
    return fixture;
  }

  /** Tape un texte dans le champ « Nom affiché » puis soumet le formulaire. */
  function typeAndSave(fixture: ReturnType<typeof openEditForm>, value: string) {
    const input: HTMLInputElement = fixture.nativeElement.querySelector('#displayName');
    input.value = value;
    input.dispatchEvent(new Event('input'));
    fixture.nativeElement.querySelector('.save').click();
  }

  it('should prefill the field with the current name when clicking "Modifier"', () => {
    const fixture = openEditForm();

    const input: HTMLInputElement = fixture.nativeElement.querySelector('#displayName');
    expect(input.value).toBe('Camille');
  });

  it('should PATCH the new name and show it', () => {
    const fixture = openEditForm();

    typeAndSave(fixture, '  Alex  ');
    const req = httpMock.expectOne(`${API_BASE_URL}/users/me`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ displayName: 'Alex' }); // espaces enlevés
    req.flush({ id: '1', displayName: 'Alex', email: 'camille@example.com' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('#displayName')).toBeNull(); // formulaire fermé
    expect(fixture.nativeElement.textContent).toContain('Alex');
  });

  it('should send null when the field is empty', () => {
    const fixture = openEditForm();

    typeAndSave(fixture, '   ');
    const req = httpMock.expectOne(`${API_BASE_URL}/users/me`);
    expect(req.request.body).toEqual({ displayName: null });
    req.flush({ id: '1', displayName: null, email: 'camille@example.com' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Non renseigné');
  });

  it('should show an error and keep the form open when saving fails', () => {
    const fixture = openEditForm();

    typeAndSave(fixture, 'Alex');
    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ message: 'Données invalides' }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.save-error')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('#displayName')).not.toBeNull();
  });

  it('should close the form without request when clicking "Annuler"', () => {
    const fixture = openEditForm();

    fixture.nativeElement.querySelector('.cancel').click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('#displayName')).toBeNull();
    httpMock.expectNone(`${API_BASE_URL}/users/me`);
  });
});
