import { HttpErrorResponse } from '@angular/common/http';

export const MESSAGE_RESEAU = 'Impossible de contacter le serveur. Vérifiez votre connexion puis réessayez.';
export const MESSAGE_INTROUVABLE = 'Élément introuvable. Actualisez la liste puis réessayez.';
export const MESSAGE_GENERIQUE = "L'enregistrement a échoué. Veuillez réessayer.";

/**
 * Traduit l'échec d'un enregistrement en message affichable dans le formulaire.
 * - 404 métier : le "detail" explicite de l'API (format problem+json), par ex. "Projet introuvable : id=99" ;
 * - statut 0 : le serveur n'a pas pu être joint (réseau, serveur arrêté, CORS) ;
 * - tout autre cas (500…) : message générique. Le corps de la réponse n'est jamais affiché,
 *   car il peut contenir des détails techniques internes.
 */
export function messageErreur(erreur: unknown): string {
  if (!(erreur instanceof HttpErrorResponse)) {
    return MESSAGE_GENERIQUE;
  }
  if (erreur.status === 0) {
    return MESSAGE_RESEAU;
  }
  if (erreur.status === 404) {
    const detail = (erreur.error as { detail?: unknown } | null)?.detail;
    return typeof detail === 'string' && detail.trim() !== '' ? detail : MESSAGE_INTROUVABLE;
  }
  return MESSAGE_GENERIQUE;
}
