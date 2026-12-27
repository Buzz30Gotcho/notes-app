import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API_BASE_URL } from '../api.config';
import { AuthService } from './auth.service';

// auth.service.spec.ts vérifie les requêtes (URL, POST ou GET, contenu envoyé).

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  // provideHttpCleintTesting() remplace le vrai serveur par le faux
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should POST to /auth/register', () => {
    // 1. PRÉPARER
    const request = {
      displayName: 'Camille',
      email: 'camille@example.com',
      password: 'motdepasse123',
    };

    // 2. AGIR
    service.register(request).subscribe();

    // 3. VÉRIFIER
    const req = httpMock.expectOne(`${API_BASE_URL}/auth/register`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);

    req.flush({});
  });

  it('should GET /users/me', () => {
    service.me().subscribe((user) => {
      expect(user.email).toBe('camille@example.com');
    });

    const req = httpMock.expectOne(`${API_BASE_URL}/users/me`);
    expect(req.request.method).toBe('GET');
    req.flush({ id: '1', displayName: 'Camille', email: 'camille@example.com' });
  });

  it('updateProfile() should PATCH /users/me and update currentUser', () => {
    service.updateProfile({ displayName: 'Alex' }).subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/users/me`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ displayName: 'Alex' });
    req.flush({ id: '1', displayName: 'Alex', email: 'camille@example.com' });
    expect(service.currentUser()?.displayName).toBe('Alex');
  });

  it('should remember the user after login (the JWT stays in the HttpOnly cookie)', () => {
    expect(service.isLoggedIn()).toBe(false);

    service.login({ email: 'camille@example.com', password: 'motdepasse123' }).subscribe();
    httpMock
      .expectOne(`${API_BASE_URL}/auth/login`)
      .flush({ user: { id: '1', displayName: 'Camille', email: 'camille@example.com' } });

    expect(service.isLoggedIn()).toBe(true);
    expect(service.currentUser()?.email).toBe('camille@example.com');
  });

  it('should POST /auth/logout and forget the user', () => {
    service.currentUser.set({ id: '1', displayName: null, email: 'camille@example.com' });

    service.logout().subscribe();
    const req = httpMock.expectOne(`${API_BASE_URL}/auth/logout`);
    expect(req.request.method).toBe('POST');
    req.flush(null, { status: 204, statusText: 'No Content' });

    expect(service.isLoggedIn()).toBe(false);
  });

  it('should forget the user even if /auth/logout fails', () => {
    service.currentUser.set({ id: '1', displayName: null, email: 'camille@example.com' });

    service.logout().subscribe();
    httpMock
      .expectOne(`${API_BASE_URL}/auth/logout`)
      .flush(null, { status: 403, statusText: 'Forbidden' });

    expect(service.isLoggedIn()).toBe(false);
  });

  it('checkSession should ask /users/me when the user is unknown (page reload)', () => {
    let result: boolean | undefined;
    service.checkSession().subscribe((r) => (result = r));

    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ id: '1', displayName: null, email: 'camille@example.com' });

    expect(result).toBe(true);
    expect(service.isLoggedIn()).toBe(true);
  });

  it('checkSession should return false when /users/me answers 401', () => {
    let result: boolean | undefined;
    service.checkSession().subscribe((r) => (result = r));

    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ message: 'Authentification requise' }, { status: 401, statusText: 'Unauthorized' });

    expect(result).toBe(false);
  });
});
