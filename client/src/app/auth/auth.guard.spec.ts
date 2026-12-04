import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';

import { authGuard } from './auth.guard';

describe('authGuard', () => {
  // Lance le guard comme le ferait le routeur.
  const runGuard = () =>
    TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
    );

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
  });

  afterEach(() => localStorage.clear());

  it('should allow access when logged in', () => {
    localStorage.setItem('accessToken', 'token-123');

    expect(runGuard()).toBe(true);
  });

  it('should redirect to /login when not logged in', () => {
    const result = runGuard();

    expect(result instanceof UrlTree).toBe(true);
    expect(result.toString()).toBe('/login');
  });
});
