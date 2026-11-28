import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { config } from 'rxjs';
import { EntreprisesComponent } from './entreprises';
import { Entreprise } from '../../models/entreprise.model';
import { MESSAGE_GENERIQUE, MESSAGE_RESEAU } from '../../utils/message-erreur';

const nextMacrotask = () => new Promise(resolve => setTimeout(resolve));

describe('EntreprisesComponent', () => {
  const api = 'http://localhost:8082/entreprise';
  const data: Entreprise[] = [
    { id: 1, nom: 'Esprit', adresse: 'Tunis' },
    { id: 2, nom: 'Sofrecom', adresse: 'Lac 2' },
  ];

  let fixture: ComponentFixture<EntreprisesComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  // --- petites aides de lecture du DOM ---------------------------------------
  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find(b => b.textContent?.includes(label)) as HTMLButtonElement;
  const inputs = () => Array.from(el.querySelectorAll<HTMLInputElement>('.form-card input'));
  const type = (input: HTMLInputElement, value: string) => {
    input.value = value;
    input.dispatchEvent(new Event('input'));
  };
  const rows = () => Array.from(el.querySelectorAll('tbody tr'));
  const render = () => fixture.detectChanges();

  /** Crée le composant et répond au chargement initial GET /all. */
  function createWith(list: Entreprise[]) {
    fixture = TestBed.createComponent(EntreprisesComponent);
    el = fixture.nativeElement;
    render(); // ngOnInit → load()
    http.expectOne(`${api}/all`).flush(list);
    render();
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [EntreprisesComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    vi.restoreAllMocks();
    config.onUnhandledError = null;
  });

  describe('chargement', () => {
    it('affiche une ligne par entreprise reçue', () => {
      createWith(data);

      expect(rows()).toHaveLength(2);
      expect(rows()[0].textContent).toContain('Esprit');
      expect(rows()[0].textContent).toContain('Tunis');
      expect(rows()[1].querySelector('.badge')?.textContent).toContain('2');
    });

    it('affiche l’état vide si la liste est vide', () => {
      createWith([]);

      expect(el.querySelector('table')).toBeNull();
      expect(el.querySelector('.empty')?.textContent).toContain('Aucune entreprise enregistrée');
    });
  });

  describe('formulaire', () => {
    it('est masqué au départ et s’ouvre vide en mode ajout', () => {
      createWith(data);
      expect(el.querySelector('.form-card')).toBeNull();

      button('Ajouter').click();
      render();

      expect(el.querySelector('.form-title')?.textContent).toContain('Nouvelle Entreprise');
      expect(inputs().map(i => i.value)).toEqual(['', '']);
      expect(button('Enregistrer')).toBeTruthy();
    });

    it('Annuler ferme le formulaire sans requête', () => {
      createWith(data);
      button('Ajouter').click();
      render();

      button('Annuler').click();
      render();

      expect(el.querySelector('.form-card')).toBeNull();
    });

    it('rouvrir en ajout après une modification réinitialise les champs et le mode', () => {
      createWith(data);
      button('Modifier').click();
      render();

      button('Ajouter').click();
      render();

      expect(el.querySelector('.form-title')?.textContent).toContain('Nouvelle');
      expect(inputs().map(i => i.value)).toEqual(['', '']);
    });
  });

  describe('ajout', () => {
    it('envoie POST /add avec les champs saisis, recharge la liste et ferme le formulaire', () => {
      createWith([]);
      button('Ajouter').click();
      render();
      const [nom, adresse] = inputs();
      type(nom, 'Esprit');
      type(adresse, 'Tunis');

      button('Enregistrer').click();

      const post = http.expectOne(`${api}/add`);
      expect(post.request.method).toBe('POST');
      expect(post.request.body).toEqual({ nom: 'Esprit', adresse: 'Tunis' });
      post.flush({ id: 1, nom: 'Esprit', adresse: 'Tunis' });

      http.expectOne(`${api}/all`).flush([{ id: 1, nom: 'Esprit', adresse: 'Tunis' }]);
      render();
      expect(el.querySelector('.form-card')).toBeNull();
      expect(rows()).toHaveLength(1);
    });
  });

  describe('modification', () => {
    it('pré-remplit le formulaire et envoie PUT /update avec l’identifiant', () => {
      createWith(data);
      button('Modifier').click();
      render();

      expect(el.querySelector('.form-title')?.textContent).toContain('Modifier Entreprise');
      expect(inputs().map(i => i.value)).toEqual(['Esprit', 'Tunis']);

      type(inputs()[1], 'Ariana');
      button('Mettre à jour').click();

      const put = http.expectOne(`${api}/update`);
      expect(put.request.method).toBe('PUT');
      expect(put.request.body).toEqual({ id: 1, nom: 'Esprit', adresse: 'Ariana' });
      put.flush({ id: 1, nom: 'Esprit', adresse: 'Ariana' });
      http.expectOne(`${api}/all`).flush(data);
      render();

      expect(el.querySelector('.form-card')).toBeNull();
    });

    it('modifie une copie : la liste affichée ne change pas avant l’enregistrement', () => {
      createWith(data);
      button('Modifier').click();
      render();

      type(inputs()[0], 'Nom provisoire');
      render();

      expect(rows()[0].textContent).toContain('Esprit');
      expect(rows()[0].textContent).not.toContain('Nom provisoire');
    });
  });

  describe('suppression', () => {
    it('après confirmation, envoie DELETE /delete/{id} puis recharge la liste', () => {
      const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(true);
      createWith(data);

      button('Supprimer').click();

      expect(confirmSpy).toHaveBeenCalledWith('Supprimer cette entreprise ?');
      const del = http.expectOne(`${api}/delete/1`);
      expect(del.request.method).toBe('DELETE');
      del.flush(null);
      http.expectOne(`${api}/all`).flush([data[1]]);
      render();

      expect(rows()).toHaveLength(1);
    });

    it('sans confirmation, n’envoie aucune requête et laisse la liste inchangée', () => {
      const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(false);
      createWith(data);
      const lignesAvant = rows().map(r => r.textContent);

      button('Supprimer').click();
      render();

      expect(confirmSpy).toHaveBeenCalledOnce();
      expect(confirmSpy).toHaveBeenCalledWith('Supprimer cette entreprise ?');
      http.expectNone(`${api}/delete/1`);
      expect(rows().map(r => r.textContent)).toEqual(lignesAvant);
      expect(rows()).toHaveLength(2);
      expect(rows()[0].textContent).toContain('Esprit');
    });
  });

  describe('échec d’enregistrement (D5)', () => {
    const message = () => el.querySelector<HTMLElement>('.form-error');
    const erreur500 = { status: 500, statusText: 'Server Error' };

    /** Ouvre le formulaire d'ajout et saisit une entreprise. */
    function ajouterEsprit() {
      createWith([]);
      button('Ajouter').click();
      render();
      type(inputs()[0], 'Esprit');
      type(inputs()[1], 'Tunis');
    }

    it('erreur 500 : message compréhensible sans détail technique, formulaire et saisie conservés', async () => {
      const nonInterceptee = vi.fn();
      config.onUnhandledError = nonInterceptee; // espion local : doit rester inutilisé
      ajouterEsprit();

      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush({ detail: 'java.lang.NullPointerException at Service.java:42' }, erreur500);
      await nextMacrotask(); // RxJS signalerait une erreur non gérée dans un setTimeout
      render();

      expect(message()?.textContent?.trim()).toBe(MESSAGE_GENERIQUE);
      expect(message()?.textContent).not.toContain('NullPointerException');
      expect(message()?.getAttribute('role')).toBe('alert');
      expect(el.querySelector('.form-card')).not.toBeNull();
      expect(inputs().map(i => i.value)).toEqual(['Esprit', 'Tunis']);
      expect(nonInterceptee).not.toHaveBeenCalled();
      // http.verify() (afterEach) prouve qu'aucun GET /all n'a rechargé la liste.
    });

    it('erreur réseau : message de connexion, formulaire conservé', () => {
      ajouterEsprit();

      button('Enregistrer').click();
      http.expectOne(`${api}/add`).error(new ProgressEvent('error')); // statut 0
      render();

      expect(message()?.textContent?.trim()).toBe(MESSAGE_RESEAU);
      expect(inputs()[0].value).toBe('Esprit');
    });

    it('erreur métier 404 en modification : affiche le message explicite de l’API', () => {
      createWith(data);
      button('Modifier').click();
      render();
      type(inputs()[1], 'Ariana');

      button('Mettre à jour').click();
      http.expectOne(`${api}/update`).flush(
        { status: 404, title: 'Ressource introuvable', detail: 'Entreprise introuvable : id=1' },
        { status: 404, statusText: 'Not Found' },
      );
      render();

      expect(message()?.textContent?.trim()).toBe('Entreprise introuvable : id=1');
      expect(el.querySelector('.form-title')?.textContent).toContain('Modifier Entreprise');
      expect(inputs().map(i => i.value)).toEqual(['Esprit', 'Ariana']);
    });

    it('corriger puis réessayer : le message disparaît dès la nouvelle tentative, puis l’enregistrement réussit', () => {
      ajouterEsprit();
      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush(null, erreur500);
      render();
      expect(message()).not.toBeNull();

      type(inputs()[0], 'Esprit Ghazala');
      button('Enregistrer').click();
      render();
      expect(message()).toBeNull(); // effacé avant même la réponse

      const nouvelEssai = http.expectOne(`${api}/add`);
      expect(nouvelEssai.request.body).toEqual({ nom: 'Esprit Ghazala', adresse: 'Tunis' });
      nouvelEssai.flush({ id: 1, nom: 'Esprit Ghazala', adresse: 'Tunis' });
      http.expectOne(`${api}/all`).flush([{ id: 1, nom: 'Esprit Ghazala', adresse: 'Tunis' }]);
      render();

      expect(el.querySelector('.form-card')).toBeNull();
      expect(message()).toBeNull();
      expect(rows()).toHaveLength(1);
    });

    it('Annuler efface le message : le formulaire rouvert ne l’affiche plus', () => {
      ajouterEsprit();
      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush(null, erreur500);
      render();

      button('Annuler').click();
      render();
      button('Ajouter').click();
      render();

      expect(message()).toBeNull();
    });

    it('ouvrir une modification efface le message d’un ajout échoué', () => {
      createWith(data);
      button('Ajouter').click();
      render();
      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush(null, erreur500);
      render();
      expect(message()).not.toBeNull();

      button('Modifier').click();
      render();

      expect(message()).toBeNull();
    });

    it('aucun message n’est affiché à l’ouverture du formulaire', () => {
      createWith(data);
      button('Ajouter').click();
      render();

      expect(message()).toBeNull();
    });
  });
});
