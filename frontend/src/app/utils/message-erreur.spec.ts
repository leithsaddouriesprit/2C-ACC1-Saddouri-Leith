import { HttpErrorResponse } from '@angular/common/http';
import { MESSAGE_GENERIQUE, MESSAGE_INTROUVABLE, MESSAGE_RESEAU, messageErreur } from './message-erreur';

describe('messageErreur', () => {
  const reponse = (status: number, error: unknown) => new HttpErrorResponse({ status, error });

  it('404 métier : renvoie le "detail" explicite de l’API', () => {
    const problem = { status: 404, title: 'Ressource introuvable', detail: 'Projet introuvable : id=99' };

    expect(messageErreur(reponse(404, problem))).toBe('Projet introuvable : id=99');
  });

  it('404 sans "detail" exploitable : message « introuvable » générique', () => {
    expect(messageErreur(reponse(404, null))).toBe(MESSAGE_INTROUVABLE);
    expect(messageErreur(reponse(404, { detail: '   ' }))).toBe(MESSAGE_INTROUVABLE);
    expect(messageErreur(reponse(404, { detail: 42 }))).toBe(MESSAGE_INTROUVABLE);
    expect(messageErreur(reponse(404, 'Not Found'))).toBe(MESSAGE_INTROUVABLE);
  });

  it('statut 0 (réseau, serveur injoignable) : message de connexion', () => {
    expect(messageErreur(reponse(0, new ProgressEvent('error')))).toBe(MESSAGE_RESEAU);
  });

  it('500 : message générique, sans reprendre le détail technique de la réponse', () => {
    const fuite = { status: 500, detail: 'java.lang.NullPointerException at ProjetServiceImpl.java:42' };

    expect(messageErreur(reponse(500, fuite))).toBe(MESSAGE_GENERIQUE);
  });

  it('autre statut d’erreur (400) : message générique', () => {
    expect(messageErreur(reponse(400, { detail: 'JSON parse error' }))).toBe(MESSAGE_GENERIQUE);
  });

  it('erreur qui n’est pas une réponse HTTP : message générique', () => {
    expect(messageErreur(new Error('inattendue'))).toBe(MESSAGE_GENERIQUE);
  });
});
