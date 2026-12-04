import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { API_BASE_URL } from '../../api.config';
import { Login } from './login';

describe('Login', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    localStorage.clear();

    await TestBed.configureTestingModule({
      imports: [Login],
      // Le faux serveur : aucune requête ne part vers le vrai back.
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should create', () => {
    const fixture = TestBed.createComponent(Login);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should not call the API when the form is empty', () => {
    const fixture = TestBed.createComponent(Login);
    const component = fixture.componentInstance as any; // accès à form et submit (protected)

    component.submit();

    httpMock.expectNone(`${API_BASE_URL}/auth/login`);
  });

  it('should POST the form to /auth/login, save the token and go to the profile', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const fixture = TestBed.createComponent(Login);
    const component = fixture.componentInstance as any;
    const formData = { email: 'camille@example.com', password: 'motdepasse123' };

    component.form.setValue(formData);
    component.submit();

    const req = httpMock.expectOne(`${API_BASE_URL}/auth/login`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(formData);
    req.flush({ accessToken: 'token-123', tokenType: 'Bearer', user: { id: '1', displayName: null, email: formData.email } });
    fixture.detectChanges();

    expect(localStorage.getItem('accessToken')).toBe('token-123');
    expect(navigate).toHaveBeenCalledWith('/profile');
  });

  it('should show an error message on 401 and not save a token', () => {
    const fixture = TestBed.createComponent(Login);
    const component = fixture.componentInstance as any;

    component.form.setValue({ email: 'camille@example.com', password: 'mauvaismdp' });
    component.submit();

    const req = httpMock.expectOne(`${API_BASE_URL}/auth/login`);
    req.flush({ message: 'Adresse e-mail ou mot de passe invalide' }, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();

    expect(localStorage.getItem('accessToken')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Adresse e-mail ou mot de passe invalide');
  });
});
