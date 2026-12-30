import { HttpClient, HttpContext, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { API_BASE_URL } from '../api.config';
import { XSRF_HEADER, authInterceptor } from './auth.interceptor';
import { AuthService, SILENT_401 } from './auth.service';

/** Crée / supprime le cookie XSRF-TOKEN dans le document de test. */
const setXsrfCookie = (value: string) => (document.cookie = `XSRF-TOKEN=${value}; path=/`);
const clearXsrfCookie = () => (document.cookie = 'XSRF-TOKEN=; path=/; max-age=0');

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let navigate: ReturnType<typeof vi.spyOn>;

  beforeEach(() => {
    clearXsrfCookie();

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  afterEach(() => {
    httpMock.verify();
    clearXsrfCookie();
  });

  it('should send cookies (withCredentials) to the API', () => {
    http.get(`${API_BASE_URL}/users/me`).subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/users/me`);
    expect(req.request.withCredentials).toBe(true);
    // Plus de header Authorization : le JWT voyage dans le cookie HttpOnly
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('should copy the XSRF-TOKEN cookie into the X-XSRF-TOKEN header on POST', () => {
    setXsrfCookie('jeton-123');

    http.post(`${API_BASE_URL}/notes`, {}).subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes`);
    expect(req.request.headers.get(XSRF_HEADER)).toBe('jeton-123');
    req.flush({});
  });

  it('should add the CSRF header on PATCH and DELETE too', () => {
    setXsrfCookie('jeton-123');

    http.patch(`${API_BASE_URL}/notes/1`, {}).subscribe();
    http.delete(`${API_BASE_URL}/notes/1`).subscribe();

    const requests = httpMock.match(`${API_BASE_URL}/notes/1`);
    expect(requests.map((r) => r.request.headers.get(XSRF_HEADER))).toEqual([
      'jeton-123',
      'jeton-123',
    ]);
    requests.forEach((r) => r.flush({}));
  });

  it('should not add the CSRF header on GET', () => {
    setXsrfCookie('jeton-123');

    http.get(`${API_BASE_URL}/notes`).subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/notes`);
    expect(req.request.headers.has(XSRF_HEADER)).toBe(false);
    req.flush([]);
  });

  it('should never send cookies or the CSRF token to another site', () => {
    setXsrfCookie('jeton-123');

    http.post('https://autre-site.example.com/data', {}).subscribe();

    const req = httpMock.expectOne('https://autre-site.example.com/data');
    expect(req.request.withCredentials).toBe(false);
    expect(req.request.headers.has(XSRF_HEADER)).toBe(false);
    req.flush({});
  });

  it('should forget the user and go to /login on 401', () => {
    const authService = TestBed.inject(AuthService);
    authService.currentUser.set({ id: '1', displayName: null, email: 'camille@example.com' });

    http.get(`${API_BASE_URL}/notes`).subscribe({
      error: () => {
        /* erreur attendue, vérifiée plus bas */
      },
    });
    httpMock
      .expectOne(`${API_BASE_URL}/notes`)
      .flush({ message: 'Authentification requise' }, { status: 401, statusText: 'Unauthorized' });

    expect(authService.isLoggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith('/login');
  });

  it('should not redirect on a 401 from /auth/login (wrong password)', () => {
    http.post(`${API_BASE_URL}/auth/login`, {}).subscribe({
      error: () => {
        /* erreur attendue, vérifiée plus bas */
      },
    });
    httpMock
      .expectOne(`${API_BASE_URL}/auth/login`)
      .flush({ message: 'Identifiants invalides' }, { status: 401, statusText: 'Unauthorized' });

    expect(navigate).not.toHaveBeenCalled();
  });

  it('should not redirect on a 401 marked SILENT_401 (simple session check)', () => {
    http
      .get(`${API_BASE_URL}/users/me`, { context: new HttpContext().set(SILENT_401, true) })
      .subscribe({
        error: () => {
          /* erreur attendue : visiteur non connecté */
        },
      });
    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ message: 'Authentification requise' }, { status: 401, statusText: 'Unauthorized' });

    expect(navigate).not.toHaveBeenCalled();
  });
});
