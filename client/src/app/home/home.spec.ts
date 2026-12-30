import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Home } from './home';

describe('Home', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  it('should present the app with its 3 features', () => {
    const fixture = TestBed.createComponent(Home);
    fixture.detectChanges();
    const el: HTMLElement = fixture.nativeElement;

    expect(el.querySelector('h1')?.textContent).toContain('Organise tes idées');
    expect(el.querySelectorAll('.feature').length).toBe(3);
  });

  it('should link to the register and login pages', () => {
    const fixture = TestBed.createComponent(Home);
    fixture.detectChanges();
    const el: HTMLElement = fixture.nativeElement;

    expect(el.querySelector('.cta-register')?.getAttribute('href')).toBe('/register');
    expect(el.querySelector('.cta-login')?.getAttribute('href')).toBe('/login');
  });
});
