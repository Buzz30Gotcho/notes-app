import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { API_BASE_URL } from '../../api.config';
import { Profile } from './profile';

describe('Profile', () => {
  let httpMock: HttpTestingController;
  let navigate: ReturnType<typeof vi.spyOn>;

  beforeEach(async () => {
    localStorage.setItem('accessToken', 'token-123');

    await TestBed.configureTestingModule({
      imports: [Profile],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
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
    expect(text).toContain('camille@example.com');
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

    expect(localStorage.getItem('accessToken')).toBeNull();
    expect(navigate).toHaveBeenCalledWith('/login');
  });

  it('should log out when clicking the button', () => {
    const fixture = TestBed.createComponent(Profile);
    fixture.detectChanges();
    httpMock
      .expectOne(`${API_BASE_URL}/users/me`)
      .flush({ id: '1', displayName: 'Camille', email: 'camille@example.com' });
    fixture.detectChanges();

    fixture.nativeElement.querySelector('button').click();

    expect(localStorage.getItem('accessToken')).toBeNull();
    expect(navigate).toHaveBeenCalledWith('/login');
  });
});
