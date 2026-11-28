import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Navbar } from './navbar';

/** Composant vide servant de cible aux routes du test. */
@Component({ template: '' })
class Vide {}

describe('Navbar', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Navbar],
      providers: [
        provideRouter([
          { path: 'entreprises', component: Vide },
          { path: 'equipes', component: Vide },
          { path: 'projets', component: Vide },
          { path: 'projets-detailles', component: Vide },
        ]),
      ],
    }).compileComponents();
  });

  function links(el: HTMLElement) {
    return Array.from(el.querySelectorAll<HTMLAnchorElement>('a.nav-item'));
  }

  it('affiche la marque et le pied de la barre latérale', () => {
    const fixture = TestBed.createComponent(Navbar);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;

    expect(el.querySelector('.brand-name')?.textContent).toContain('DevOps');
    expect(el.querySelector('.sidebar-footer')?.textContent).toContain('Spring Boot + Angular');
  });

  it('propose un lien par page, avec son libellé et sa route', () => {
    const fixture = TestBed.createComponent(Navbar);
    fixture.detectChanges();

    const items = links(fixture.nativeElement).map(a => ({
      href: a.getAttribute('href'),
      label: a.querySelector('span:not(.nav-icon)')?.textContent,
    }));

    expect(items).toEqual([
      { href: '/entreprises', label: 'Entreprises' },
      { href: '/equipes', label: 'Équipes' },
      { href: '/projets', label: 'Projets' },
      { href: '/projets-detailles', label: 'Projets Détaillés' },
    ]);
  });

  it('marque comme actif uniquement le lien de la route courante', async () => {
    const fixture = TestBed.createComponent(Navbar);
    fixture.detectChanges();

    await TestBed.inject(Router).navigateByUrl('/equipes');
    fixture.detectChanges();

    const actifs = links(fixture.nativeElement).filter(a => a.classList.contains('active'));
    expect(actifs.map(a => a.getAttribute('href'))).toEqual(['/equipes']);
  });
});
