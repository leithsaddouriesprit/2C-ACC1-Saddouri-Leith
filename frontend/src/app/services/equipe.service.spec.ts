import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { EquipeService } from './equipe.service';
import { Equipe } from '../models/equipe.model';

describe('EquipeService', () => {
  const api = 'http://localhost:8082/equipe';
  let service: EquipeService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(EquipeService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getAll() envoie GET /all et renvoie la liste avec l’entreprise', () => {
    const data: Equipe[] = [{ id: 1, nom: 'Alpha', specialite: 'DevOps', entreprise: { id: 10, nom: 'Esprit' } }];
    let result: Equipe[] | undefined;

    service.getAll().subscribe(r => (result = r));

    const req = http.expectOne(`${api}/all`);
    expect(req.request.method).toBe('GET');
    req.flush(data);
    expect(result).toEqual(data);
  });

  it('getById() envoie GET /get/{id}', () => {
    service.getById(1).subscribe();

    const req = http.expectOne(`${api}/get/1`);
    expect(req.request.method).toBe('GET');
    req.flush({ id: 1, nom: 'Alpha', specialite: 'DevOps' });
  });

  it('add() envoie POST /add avec la référence d’entreprise', () => {
    const e: Equipe = { nom: 'Alpha', specialite: 'DevOps', entreprise: { id: 10 } };

    service.add(e).subscribe();

    const req = http.expectOne(`${api}/add`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(e);
    req.flush({ id: 1, ...e });
  });

  it('update() envoie PUT /update', () => {
    const e: Equipe = { id: 1, nom: 'Alpha 2', specialite: 'DevOps' };

    service.update(e).subscribe();

    const req = http.expectOne(`${api}/update`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(e);
    req.flush(e);
  });

  it('delete() envoie DELETE /delete/{id}', () => {
    service.delete(1).subscribe();

    const req = http.expectOne(`${api}/delete/1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });

  it('assignToEntreprise() envoie PUT /assign-entreprise/{equipeId}/{entrepriseId} avec un corps vide', () => {
    service.assignToEntreprise(1, 10).subscribe();

    const req = http.expectOne(`${api}/assign-entreprise/1/10`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({});
    req.flush({ id: 1, nom: 'Alpha', specialite: 'DevOps', entreprise: { id: 10 } });
  });
});
