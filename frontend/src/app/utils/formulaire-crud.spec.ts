import { HttpErrorResponse } from '@angular/common/http';
import { config, NEVER, of, Subject, throwError } from 'rxjs';
import { FormulaireCrud, supprimerApresConfirmation } from './formulaire-crud';
import { MESSAGE_GENERIQUE, MESSAGE_RESEAU } from './message-erreur';

interface Fiche {
  id?: number;
  nom: string;
  cout: number;
}

const nextMacrotask = () => new Promise(resolve => setTimeout(resolve));

describe('FormulaireCrud', () => {
  let form: FormulaireCrud<Fiche>;

  beforeEach(() => {
    form = new FormulaireCrud<Fiche>(() => ({ nom: '', cout: 0 }));
  });

  afterEach(() => {
    config.onUnhandledError = null;
    vi.restoreAllMocks();
  });

  describe('ouverture, saisie et fermeture', () => {
    it('est fermé au départ, en mode ajout, sans erreur, avec la valeur initiale', () => {
      expect(form.visible()).toBe(false);
      expect(form.enEdition()).toBe(false);
      expect(form.erreur()).toBeNull();
      expect(form.courant()).toEqual({ nom: '', cout: 0 });
    });

    it('ouvrirAjout() ouvre en mode ajout avec une valeur initiale neuve', () => {
      form.modifier('nom', 'ancienne saisie');

      form.ouvrirAjout();

      expect(form.visible()).toBe(true);
      expect(form.enEdition()).toBe(false);
      expect(form.courant()).toEqual({ nom: '', cout: 0 });
    });

    it('ouvrirEdition() ouvre en mode modification sur une copie de l’élément', () => {
      const element: Fiche = { id: 1, nom: 'Esprit', cout: 10 };

      form.ouvrirEdition(element);
      form.modifier('nom', 'Modifié');

      expect(form.visible()).toBe(true);
      expect(form.enEdition()).toBe(true);
      expect(form.courant()).toEqual({ id: 1, nom: 'Modifié', cout: 10 });
      expect(element.nom).toBe('Esprit'); // l'élément de la liste n'est pas modifié
    });

    it('modifier() met à jour un seul champ, avec son type', () => {
      form.modifier('cout', 1500.5);

      expect(form.courant()).toEqual({ nom: '', cout: 1500.5 });
    });

    it('fermer() masque le formulaire et efface le message', () => {
      form.ouvrirAjout();
      form.erreur.set('Erreur précédente');

      form.fermer();

      expect(form.visible()).toBe(false);
      expect(form.erreur()).toBeNull();
    });

    it('chaque ouverture efface le message d’une tentative précédente', () => {
      form.ouvrirAjout();
      form.erreur.set('Erreur précédente');
      form.ouvrirEdition({ id: 2, nom: 'X', cout: 1 });
      expect(form.erreur()).toBeNull();

      form.erreur.set('Erreur précédente');
      form.ouvrirAjout();
      expect(form.erreur()).toBeNull();
    });
  });

  describe('enregistrer()', () => {
    it('transmet le mode (ajout ou modification) à la requête', () => {
      const envoyer = vi.fn(() => of(null));

      form.ouvrirAjout();
      form.enregistrer(envoyer, () => undefined);
      form.ouvrirEdition({ id: 1, nom: 'X', cout: 1 });
      form.enregistrer(envoyer, () => undefined);

      expect(envoyer.mock.calls).toEqual([[false], [true]]);
    });

    it('succès : exécute apresSucces() puis ferme le formulaire', () => {
      const ordre: string[] = [];
      form.ouvrirAjout();

      form.enregistrer(() => of({ id: 1 }), () => ordre.push(`rechargement (formulaire visible : ${form.visible()})`));

      expect(ordre).toEqual(['rechargement (formulaire visible : true)']);
      expect(form.visible()).toBe(false);
      expect(form.erreur()).toBeNull();
    });

    it('échec 500 : message générique, formulaire et saisie conservés, aucun rechargement ni erreur non interceptée', async () => {
      const nonInterceptee = vi.fn();
      config.onUnhandledError = nonInterceptee;
      const apresSucces = vi.fn();
      form.ouvrirAjout();
      form.modifier('nom', 'Esprit');

      form.enregistrer(() => throwError(() => new HttpErrorResponse({ status: 500 })), apresSucces);
      await nextMacrotask();

      expect(form.erreur()).toBe(MESSAGE_GENERIQUE);
      expect(form.visible()).toBe(true);
      expect(form.courant().nom).toBe('Esprit');
      expect(apresSucces).not.toHaveBeenCalled();
      expect(nonInterceptee).not.toHaveBeenCalled();
    });

    it('échec réseau : message de connexion', () => {
      form.ouvrirAjout();

      form.enregistrer(() => throwError(() => new HttpErrorResponse({ status: 0 })), () => undefined);

      expect(form.erreur()).toBe(MESSAGE_RESEAU);
    });

    it('échec 404 métier : message explicite de l’API', () => {
      form.ouvrirEdition({ id: 1, nom: 'X', cout: 1 });
      const problem = { status: 404, detail: 'Projet introuvable : id=1' };

      form.enregistrer(() => throwError(() => new HttpErrorResponse({ status: 404, error: problem })), () => undefined);

      expect(form.erreur()).toBe('Projet introuvable : id=1');
      expect(form.enEdition()).toBe(true);
    });

    it('nouvelle tentative : le message disparaît dès l’envoi, avant la réponse', () => {
      form.ouvrirAjout();
      form.enregistrer(() => throwError(() => new HttpErrorResponse({ status: 500 })), () => undefined);
      expect(form.erreur()).not.toBeNull();

      const reponse = new Subject<unknown>();
      form.enregistrer(() => reponse, () => undefined);
      expect(form.erreur()).toBeNull();
      expect(form.visible()).toBe(true);

      reponse.next({ id: 1 });
      expect(form.visible()).toBe(false);
    });

    it('requête en cours : le formulaire reste ouvert tant qu’aucune réponse n’est arrivée', () => {
      form.ouvrirAjout();

      form.enregistrer(() => NEVER, () => undefined);

      expect(form.visible()).toBe(true);
      expect(form.erreur()).toBeNull();
    });
  });
});

describe('supprimerApresConfirmation', () => {
  afterEach(() => vi.restoreAllMocks());

  it('après confirmation : supprime puis exécute apresSucces()', () => {
    const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(true);
    const supprimer = vi.fn(() => of(null));
    const apresSucces = vi.fn();

    supprimerApresConfirmation('Supprimer cet élément ?', supprimer, apresSucces);

    expect(confirmSpy).toHaveBeenCalledWith('Supprimer cet élément ?');
    expect(supprimer).toHaveBeenCalledOnce();
    expect(apresSucces).toHaveBeenCalledOnce();
  });

  it('sans confirmation : ni suppression ni rechargement', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    const supprimer = vi.fn(() => of(null));
    const apresSucces = vi.fn();

    supprimerApresConfirmation('Supprimer cet élément ?', supprimer, apresSucces);

    expect(supprimer).not.toHaveBeenCalled();
    expect(apresSucces).not.toHaveBeenCalled();
  });
});
