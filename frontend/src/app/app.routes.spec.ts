import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';
import { EntreprisesComponent } from './pages/entreprises/entreprises';
import { EquipesComponent } from './pages/equipes/equipes';
import { ProjetsComponent } from './pages/projets/projets';
import { ProjetsDetaillesComponent } from './pages/projets-detailles/projets-detailles';

describe('routes', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      // Les pages appellent l'API au démarrage : HttpClient est simulé, aucune réponse n'est attendue ici.
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
  });

  it('redirige la racine vers /entreprises', async () => {
    const harness = await RouterTestingHarness.create();

    const page = await harness.navigateByUrl('/', EntreprisesComponent);

    expect(page).toBeInstanceOf(EntreprisesComponent);
    expect(TestBed.inject(Router).url).toBe('/entreprises');
  });

  it.each([
    ['/entreprises', EntreprisesComponent],
    ['/equipes', EquipesComponent],
    ['/projets', ProjetsComponent],
    ['/projets-detailles', ProjetsDetaillesComponent],
  ])('%s affiche la page attendue', async (url, component) => {
    const harness = await RouterTestingHarness.create();

    expect(await harness.navigateByUrl(url, component as never)).toBeInstanceOf(component);
  });
});
