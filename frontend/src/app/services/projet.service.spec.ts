import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ProjetService } from './projet.service';
import { Projet } from '../models/projet.model';

describe('ProjetService', () => {
  const api = 'http://localhost:8082/projet';
  let service: ProjetService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ProjetService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getAll() envoie GET /all et renvoie la liste', () => {
    const data: Projet[] = [{ id: 1, sujet: 'CI/CD' }];
    let result: Projet[] | undefined;

    service.getAll().subscribe(r => (result = r));

    const req = http.expectOne(`${api}/all`);
    expect(req.request.method).toBe('GET');
    req.flush(data);
    expect(result).toEqual(data);
  });

  it('getById() envoie GET /get/{id}', () => {
    service.getById(2).subscribe();

    const req = http.expectOne(`${api}/get/2`);
    expect(req.request.method).toBe('GET');
    req.flush({ id: 2, sujet: 'X' });
  });

  it('add() envoie POST /add avec le projet', () => {
    service.add({ sujet: 'CI/CD' }).subscribe();

    const req = http.expectOne(`${api}/add`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ sujet: 'CI/CD' });
    req.flush({ id: 1, sujet: 'CI/CD' });
  });

  it('update() envoie PUT /update', () => {
    service.update({ id: 1, sujet: 'Supervision' }).subscribe();

    const req = http.expectOne(`${api}/update`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ id: 1, sujet: 'Supervision' });
    req.flush({ id: 1, sujet: 'Supervision' });
  });

  it('delete() envoie DELETE /delete/{id}', () => {
    service.delete(4).subscribe();

    const req = http.expectOne(`${api}/delete/4`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });
});
