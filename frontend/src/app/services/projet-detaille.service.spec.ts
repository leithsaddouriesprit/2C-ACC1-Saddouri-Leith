import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ProjetDetailleService } from './projet-detaille.service';
import { ProjetDetaille } from '../models/projet-detaille.model';

describe('ProjetDetailleService', () => {
  const api = 'http://localhost:8082/projet-detaille';
  const detail: ProjetDetaille = {
    description: 'Jenkins', technologie: 'Jenkins', coutProvisoire: 1500.5, dateDebut: '2026-01-15',
  };
  let service: ProjetDetailleService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ProjetDetailleService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getAll() envoie GET /all et renvoie la liste', () => {
    let result: ProjetDetaille[] | undefined;

    service.getAll().subscribe(r => (result = r));

    const req = http.expectOne(`${api}/all`);
    expect(req.request.method).toBe('GET');
    req.flush([{ id: 1, ...detail }]);
    expect(result).toEqual([{ id: 1, ...detail }]);
  });

  it('getById() envoie GET /get/{id}', () => {
    service.getById(1).subscribe();

    const req = http.expectOne(`${api}/get/1`);
    expect(req.request.method).toBe('GET');
    req.flush({ id: 1, ...detail });
  });

  it('add() envoie POST /add avec la date ISO, le coût et le projet', () => {
    const body: ProjetDetaille = { ...detail, projet: { id: 20 } };

    service.add(body).subscribe();

    const req = http.expectOne(`${api}/add`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(body);
    req.flush({ id: 1, ...detail });
  });

  it('update() envoie PUT /update', () => {
    service.update({ id: 1, ...detail }).subscribe();

    const req = http.expectOne(`${api}/update`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body.id).toBe(1);
    req.flush({ id: 1, ...detail });
  });

  it('delete() envoie DELETE /delete/{id}', () => {
    service.delete(1).subscribe();

    const req = http.expectOne(`${api}/delete/1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });

  it('assignToProjet() envoie PUT /assign-projet/{detailId}/{projetId} avec un corps vide', () => {
    service.assignToProjet(1, 20).subscribe();

    const req = http.expectOne(`${api}/assign-projet/1/20`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({});
    req.flush({ id: 1, ...detail });
  });
});
