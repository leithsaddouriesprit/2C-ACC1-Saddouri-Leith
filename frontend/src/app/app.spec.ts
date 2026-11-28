import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('should render the navbar with its brand and navigation links', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector('app-navbar .brand-name')?.textContent).toContain('DevOps');

    const links = Array.from(compiled.querySelectorAll<HTMLAnchorElement>('app-navbar a.nav-item'));
    expect(links.map(a => a.getAttribute('href'))).toEqual([
      '/entreprises',
      '/equipes',
      '/projets',
      '/projets-detailles',
    ]);
  });

  it('should render the router outlet inside the main content area', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector('main.main-content router-outlet')).not.toBeNull();
  });
});
