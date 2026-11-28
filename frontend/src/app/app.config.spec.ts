import { TestBed } from '@angular/core/testing';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { appConfig } from './app.config';
import { routes } from './app.routes';

describe('appConfig', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: appConfig.providers });
  });

  it('fournit HttpClient aux services', () => {
    expect(TestBed.inject(HttpClient)).toBeTruthy();
  });

  it('enregistre les routes de l’application dans le routeur', () => {
    expect(TestBed.inject(Router).config).toEqual(routes);
  });
});
