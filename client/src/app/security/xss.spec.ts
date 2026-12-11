import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { API_BASE_URL } from '../api.config';
import { Profile } from '../auth/profile/profile';
import { CategoryList } from '../categories/category-list/category-list';
import { NoteList } from '../notes/note-list/note-list';

/**
 * Protection XSS côté front.
 *
 * Scénario : un attaquant enregistre du HTML/JavaScript dans une donnée (titre de note,
 * nom de catégorie, nom affiché…). Quand la page l'affiche, ce code ne doit JAMAIS
 * s'exécuter ni créer de balise : il doit apparaître comme du simple TEXTE.
 *
 * Angular le garantit avec l'interpolation {{ }} (échappement automatique), tant qu'on
 * n'utilise pas [innerHTML] ni bypassSecurityTrust*. Ces tests vérifient le résultat
 * dans le DOM réel du composant.
 */

/** Charges XSS classiques : si l'une s'exécute, elle passe window.__xss à true. */
const PAYLOADS = [
  '<script>window.__xss = true</script>',
  '<img src="x" onerror="window.__xss = true">',
  '<svg onload="window.__xss = true"></svg>',
  '<a href="javascript:window.__xss = true">clic</a>',
  '"><iframe src="javascript:window.__xss = true"></iframe>',
];

/** Balises qu'aucune donnée utilisateur ne doit pouvoir créer. */
const DANGEROUS_ELEMENTS = 'script, img, svg, iframe, a[href^="javascript"]';

const xssFlag = () => (window as unknown as { __xss?: boolean }).__xss;

describe('Protection XSS', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    delete (window as unknown as { __xss?: boolean }).__xss;

    await TestBed.configureTestingModule({
      imports: [NoteList, CategoryList, Profile],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    delete (window as unknown as { __xss?: boolean }).__xss;
  });

  describe.each(PAYLOADS)('avec la charge %s', (payload) => {
    it('affiche une note piégée comme du texte (titre, contenu, catégorie)', async () => {
      const fixture = TestBed.createComponent(NoteList);
      fixture.detectChanges();

      httpMock.expectOne(`${API_BASE_URL}/notes`).flush([
        {
          id: 'n1',
          title: payload,
          content: payload,
          date: null,
          status: 'active',
          categoryId: 'c1',
          createdAt: '2026-12-11T10:00:00Z',
          updatedAt: '2026-12-11T10:00:00Z',
        },
      ]);
      httpMock
        .expectOne(`${API_BASE_URL}/categories`)
        .flush([{ id: 'c1', name: payload, color: null }]);
      fixture.detectChanges();
      await fixture.whenStable();

      const note: HTMLElement = fixture.nativeElement.querySelector('.note-body');
      // Le texte est affiché tel quel, caractère par caractère...
      expect(note.querySelector('.note-title')?.textContent).toBe(payload);
      expect(note.querySelector('.note-content')?.textContent).toBe(payload);
      expect(note.textContent).toContain(payload);
      // ...mais aucune balise n'a été créée, et rien ne s'est exécuté.
      expect(note.querySelector(DANGEROUS_ELEMENTS)).toBeNull();
      expect(xssFlag()).toBeUndefined();
    });

    it('affiche une catégorie piégée comme du texte', async () => {
      const fixture = TestBed.createComponent(CategoryList);
      fixture.detectChanges();

      httpMock
        .expectOne(`${API_BASE_URL}/categories`)
        .flush([{ id: 'c1', name: payload, color: null }]);
      fixture.detectChanges();
      await fixture.whenStable();

      const list: HTMLElement = fixture.nativeElement.querySelector('.category-list');
      expect(list.querySelector('.category-name')?.textContent).toBe(payload);
      expect(list.querySelector(DANGEROUS_ELEMENTS)).toBeNull();
      expect(xssFlag()).toBeUndefined();
    });

    it("affiche un nom d'utilisateur piégé comme du texte", async () => {
      const fixture = TestBed.createComponent(Profile);
      fixture.detectChanges();

      httpMock
        .expectOne(`${API_BASE_URL}/users/me`)
        .flush({ id: '1', displayName: payload, email: 'camille@example.com' });
      fixture.detectChanges();
      await fixture.whenStable();

      const page: HTMLElement = fixture.nativeElement;
      expect(page.textContent).toContain(payload);
      expect(page.querySelector(DANGEROUS_ELEMENTS)).toBeNull();
      expect(xssFlag()).toBeUndefined();
    });
  });

  it("n'injecte pas de CSS piégé via la couleur d'une catégorie", () => {
    // Défense en profondeur : l'API refuse déjà ces couleurs (testé côté back).
    const fixture = TestBed.createComponent(CategoryList);
    fixture.detectChanges();

    httpMock
      .expectOne(`${API_BASE_URL}/categories`)
      .flush([
        { id: 'c1', name: 'Sport', color: 'red; background-image: url(javascript:alert(1))' },
      ]);
    fixture.detectChanges();

    const swatch: HTMLElement = fixture.nativeElement.querySelector('.swatch');
    expect(swatch.getAttribute('style') ?? '').not.toContain('javascript');
  });
});
