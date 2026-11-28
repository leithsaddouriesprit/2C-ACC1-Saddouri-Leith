import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { EntrepriseService } from './entreprise.service';
import { Entreprise } from '../models/entreprise.model';

describe('EntrepriseService', () => {
  const api = 'http://localhost:8082/entreprise';
  let service: EntrepriseService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(EntrepriseService);
    http = TestBed.inject(HttpTestingController);
  });

  // Échoue si une requête inattendue est restée sans réponse.
  afterEach(() => http.verify());

  it('getAll() envoie GET /all et renvoie la liste', () => {
    const data: Entreprise[] = [{ id: 1, nom: 'Esprit', adresse: 'Tunis' }];
    let result: Entreprise[] | undefined;

    service.getAll().subscribe(r => (result = r));

    const req = http.expectOne(`${api}/all`);
    expect(req.request.method).toBe('GET');
    req.flush(data);
    expect(result).toEqual(data);
  });

  it('getById() envoie GET /get/{id}', () => {
    service.getById(3).subscribe();

    const req = http.expectOne(`${api}/get/3`);
    expect(req.request.method).toBe('GET');
    req.flush({ id: 3, nom: 'X', adresse: 'Y' });
  });

  it('add() envoie POST /add avec l’entreprise dans le corps', () => {
    const e: Entreprise = { nom: 'Esprit', adresse: 'Tunis' };

    service.add(e).subscribe();

    const req = http.expectOne(`${api}/add`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(e);
    req.flush({ id: 1, ...e });
  });

  it('update() envoie PUT /update avec l’identifiant dans le corps', () => {
    const e: Entreprise = { id: 1, nom: 'Esprit', adresse: 'Ariana' };

    service.update(e).subscribe();

    const req = http.expectOne(`${api}/update`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(e);
    req.flush(e);
  });

  it('delete() envoie DELETE /delete/{id}', () => {
    service.delete(5).subscribe();

    const req = http.expectOne(`${api}/delete/5`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });

  it('propage une erreur HTTP à l’abonné', () => {
    let status: number | undefined;

    service.getAll().subscribe({ error: err => (status = err.status) });

    http.expectOne(`${api}/all`).flush('Erreur', { status: 500, statusText: 'Server Error' });
    expect(status).toBe(500);
  });
});
