import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API_BASE_URL } from '../api.config';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should add the Bearer token to API requests when logged in', () => {
    localStorage.setItem('accessToken', 'token-123');

    http.get(`${API_BASE_URL}/users/me`).subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/users/me`);
    expect(req.request.headers.get('Authorization')).toBe('Bearer token-123');
    req.flush({});
  });

  it('should not add a header when not logged in', () => {
    http.get(`${API_BASE_URL}/users/me`).subscribe();

    const req = httpMock.expectOne(`${API_BASE_URL}/users/me`);
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('should never send the token to another site', () => {
    localStorage.setItem('accessToken', 'token-123');

    http.get('https://autre-site.example.com/data').subscribe();

    const req = httpMock.expectOne('https://autre-site.example.com/data');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });
});
