import { signal, WritableSignal } from '@angular/core';
import { Observable } from 'rxjs';
import { messageErreur } from './message-erreur';

/**
 * État et comportement communs aux formulaires d'ajout/modification des pages CRUD.
 * Chaque page en possède une instance (composition) et garde ses particularités :
 * valeurs initiales, construction du payload, associations, messages de confirmation.
 */
export class FormulaireCrud<T extends object> {
  /** Formulaire affiché ? */
  readonly visible = signal(false);
  /** Modification d'un élément existant (true) ou ajout (false). */
  readonly enEdition = signal(false);
  /** Saisie en cours. */
  readonly courant: WritableSignal<T>;
  /** Message d'échec d'enregistrement affiché dans le formulaire (null : aucun). */
  readonly erreur = signal<string | null>(null);

  /** @param valeurInitiale fabrique un objet neuf pour chaque ouverture en ajout */
  constructor(private readonly valeurInitiale: () => T) {
    this.courant = signal(valeurInitiale());
  }

  ouvrirAjout(): void {
    this.ouvrir(this.valeurInitiale(), false);
  }

  /** Ouvre le formulaire sur une copie : la liste affichée ne change pas avant l'enregistrement. */
  ouvrirEdition(element: T): void {
    this.ouvrir({ ...element }, true);
  }

  fermer(): void {
    this.visible.set(false);
    this.erreur.set(null);
  }

  modifier<K extends keyof T>(champ: K, valeur: T[K]): void {
    this.courant.update(c => ({ ...c, [champ]: valeur }));
  }

  /**
   * Envoie l'ajout ou la modification.
   * Succès : apresSucces() (rechargement de la liste) puis fermeture.
   * Échec : formulaire et saisie conservés, liste non rechargée, message affiché.
   *
   * @param envoyer reçoit enEdition() et renvoie la requête HTTP à exécuter
   */
  enregistrer(envoyer: (enEdition: boolean) => Observable<unknown>, apresSucces: () => void): void {
    this.erreur.set(null); // nouvelle tentative : l'ancien message disparaît
    envoyer(this.enEdition()).subscribe({
      next: () => {
        apresSucces();
        this.fermer();
      },
      error: (err: unknown) => this.erreur.set(messageErreur(err)),
    });
  }

  private ouvrir(valeur: T, enEdition: boolean): void {
    this.courant.set(valeur);
    this.enEdition.set(enEdition);
    this.erreur.set(null);
    this.visible.set(true);
  }
}

/** Demande confirmation, puis supprime et exécute apresSucces() (rechargement de la liste). */
export function supprimerApresConfirmation(
  message: string,
  supprimer: () => Observable<unknown>,
  apresSucces: () => void,
): void {
  if (confirm(message)) {
    supprimer().subscribe(() => apresSucces());
  }
}
