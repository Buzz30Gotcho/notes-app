import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  RouterStateSnapshot,
  UrlTree,
  provideRouter,
} from '@angular/router';
import { Observable } from 'rxjs';

import { API_BASE_URL } from '../api.config';
import { authGuard } from './auth.guard';
import { AuthService } from './auth.service';

describe('authGuard', () => {
  let httpMock: HttpTestingController;

  // Lance le guard comme le ferait le routeur et récupère sa réponse.
  const runGuard = () => {
    let result: boolean | UrlTree | undefined;
    const guardResult = TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
    ) as Observable<boolean | UrlTree>;
    guardResult.subscribe((r) => (result = r));
    return () => result;
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should allow access when the user is already known', () => {
    TestBed.inject(AuthService).currentUser.set({
      id: '1',
      displayName: null,
      email: 'camille@example.com',
    });

    expect(runGuard()()).toBe(true);
  });

  it('should ask /users/me after a page reload and allow access if the cookie is valid', () => {
    const result = runGuard();

    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ id: '1', displayName: null, email: 'camille@example.com' });

    expect(result()).toBe(true);
  });

  it('should redirect to /login when not logged in', () => {
    const result = runGuard();

    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ message: 'Authentification requise' }, { status: 401, statusText: 'Unauthorized' });

    expect(result() instanceof UrlTree).toBe(true);
    expect(result()?.toString()).toBe('/login');
  });
});
