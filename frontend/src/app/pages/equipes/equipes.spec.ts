import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { config } from 'rxjs';
import { EquipesComponent } from './equipes';
import { Equipe } from '../../models/equipe.model';
import { Entreprise } from '../../models/entreprise.model';
import { MESSAGE_GENERIQUE, MESSAGE_RESEAU } from '../../utils/message-erreur';

const nextMacrotask = () => new Promise(resolve => setTimeout(resolve));

describe('EquipesComponent', () => {
  const api = 'http://localhost:8082/equipe';
  const entreprisesApi = 'http://localhost:8082/entreprise';
  const entreprises: Entreprise[] = [
    { id: 10, nom: 'Esprit', adresse: 'Tunis' },
    { id: 11, nom: 'Sofrecom', adresse: 'Lac 2' },
  ];
  const equipes: Equipe[] = [
    { id: 1, nom: 'Alpha', specialite: 'DevOps', entreprise: { id: 10, nom: 'Esprit' } },
    { id: 2, nom: 'Beta', specialite: 'Backend' },
  ];

  let fixture: ComponentFixture<EquipesComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find(b => b.textContent?.includes(label)) as HTMLButtonElement;
  const inputs = () => Array.from(el.querySelectorAll<HTMLInputElement>('.form-card input'));
  const select = () => el.querySelector<HTMLSelectElement>('.form-card select')!;
  const type = (input: HTMLInputElement, value: string) => {
    input.value = value;
    input.dispatchEvent(new Event('input'));
  };
  const SELECTIONNER = '-- Sélectionner une entreprise --';
  /** Choisit une option par son libellé, comme un utilisateur, puis déclenche "change". */
  const choose = (label: string) => {
    const option = Array.from(select().options).find(o => o.textContent?.trim() === label);
    if (!option) throw new Error(`Option introuvable : ${label}`);
    option.selected = true;
    select().dispatchEvent(new Event('change'));
  };
  /** Libellé de l'option réellement sélectionnée dans le DOM. */
  const selectionAffichee = () => select().options[select().selectedIndex]?.textContent?.trim();
  const rows = () => Array.from(el.querySelectorAll('tbody tr'));
  const render = () => fixture.detectChanges();
  /** ngModel écrit sa valeur dans le <select> de façon asynchrone : on attend la stabilité d'Angular. */
  const stabiliser = async () => {
    render();
    await fixture.whenStable();
    render();
  };

  /** Le composant charge deux listes au démarrage : les équipes et les entreprises du menu déroulant. */
  function createWith(list: Equipe[]) {
    fixture = TestBed.createComponent(EquipesComponent);
    el = fixture.nativeElement;
    render();
    http.expectOne(`${api}/all`).flush(list);
    http.expectOne(`${entreprisesApi}/all`).flush(entreprises);
    render();
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [EquipesComponent],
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
    it('affiche les équipes avec le nom de l’entreprise, ou un tiret sans entreprise', () => {
      createWith(equipes);

      expect(rows()).toHaveLength(2);
      expect(rows()[0].textContent).toContain('Alpha');
      expect(rows()[0].querySelector('.chip')?.textContent).toContain('DevOps');
      expect(rows()[0].textContent).toContain('Esprit');
      expect(rows()[1].children[3].textContent?.trim()).toBe('—');
    });

    it('affiche un tiret si l’entreprise reçue n’a pas de nom', () => {
      createWith([{ id: 3, nom: 'Gamma', specialite: 'QA', entreprise: { id: 10 } }]);

      expect(rows()[0].children[3].textContent?.trim()).toBe('—');
    });

    it('affiche l’état vide si la liste est vide', () => {
      createWith([]);

      expect(el.querySelector('.empty')?.textContent).toContain('Aucune équipe enregistrée');
    });

    it('propose les entreprises chargées dans le menu déroulant, « Sélectionner » affiché en ajout', async () => {
      createWith([]);
      button('Ajouter').click();
      await stabiliser();

      expect(Array.from(select().options).map(o => o.textContent?.trim())).toEqual([SELECTIONNER, 'Esprit', 'Sofrecom']);
      expect(selectionAffichee()).toBe(SELECTIONNER);
    });
  });

  describe('ajout', () => {
    it('avec une entreprise choisie : envoie entreprise {id} dans POST /add', async () => {
      createWith([]);
      button('Ajouter').click();
      await stabiliser(); // comme dans le navigateur : le formulaire est affiché avant tout choix
      const [nom, specialite] = inputs();
      type(nom, 'Alpha');
      type(specialite, 'DevOps');
      choose('Sofrecom');

      button('Enregistrer').click();

      const post = http.expectOne(`${api}/add`);
      expect(post.request.method).toBe('POST');
      expect(post.request.body).toEqual({ nom: 'Alpha', specialite: 'DevOps', entreprise: { id: 11 } });
      post.flush({ id: 1 });
      http.expectOne(`${api}/all`).flush([]);
      render();
      expect(el.querySelector('.form-card')).toBeNull();
    });

    it('sans entreprise choisie : envoie "entreprise": null (aucune entreprise, demande explicite)', () => {
      createWith([]);
      button('Ajouter').click();
      render();
      type(inputs()[0], 'Beta');

      button('Enregistrer').click();

      const post = http.expectOne(`${api}/add`);
      expect(post.request.body).toEqual({ nom: 'Beta', specialite: '', entreprise: null });
      // Contrairement à undefined, null est conservé par JSON.stringify : le backend le reçoit.
      expect(JSON.stringify(post.request.body)).toContain('"entreprise":null');
      post.flush({ id: 2 });
      http.expectOne(`${api}/all`).flush([]);
    });

    it('revenir à « Sélectionner » remplace l’entreprise choisie par null', async () => {
      createWith([]);
      button('Ajouter').click();
      await stabiliser();
      choose('Esprit');
      choose(SELECTIONNER);
      await stabiliser();
      expect(selectionAffichee()).toBe(SELECTIONNER);

      button('Enregistrer').click();

      const post = http.expectOne(`${api}/add`);
      expect(post.request.body.entreprise).toBeNull();
      post.flush({ id: 3 });
      http.expectOne(`${api}/all`).flush([]);
    });
  });

  describe('modification', () => {
    it('pré-remplit les champs et envoie PUT /update en conservant l’entreprise de l’équipe', () => {
      createWith(equipes);
      button('Modifier').click();
      render();

      expect(el.querySelector('.form-title')?.textContent).toContain('Modifier Équipe');
      expect(inputs().map(i => i.value)).toEqual(['Alpha', 'DevOps']);

      type(inputs()[1], 'SRE');
      button('Mettre à jour').click();

      const put = http.expectOne(`${api}/update`);
      expect(put.request.method).toBe('PUT');
      expect(put.request.body).toEqual({ id: 1, nom: 'Alpha', specialite: 'SRE', entreprise: { id: 10 } });
      put.flush(equipes[0]);
      http.expectOne(`${api}/all`).flush(equipes);
    });

    it('D6 dissociation : revenir sur « Sélectionner » l’affiche et envoie "entreprise": null', async () => {
      createWith(equipes);
      button('Modifier').click();
      await stabiliser();
      choose(SELECTIONNER);
      await stabiliser();
      expect(selectionAffichee()).toBe(SELECTIONNER);

      button('Mettre à jour').click();

      const put = http.expectOne(`${api}/update`);
      expect(put.request.body).toEqual({ id: 1, nom: 'Alpha', specialite: 'DevOps', entreprise: null });
      put.flush({ ...equipes[0], entreprise: null });
      http.expectOne(`${api}/all`).flush(equipes);
    });

    it('D6 changement : choisir une autre entreprise l’affiche et envoie son identifiant numérique', async () => {
      createWith(equipes);
      button('Modifier').click();
      await stabiliser();
      choose('Sofrecom');
      await stabiliser();
      expect(selectionAffichee()).toBe('Sofrecom');

      button('Mettre à jour').click();

      const put = http.expectOne(`${api}/update`);
      expect(put.request.body.entreprise).toEqual({ id: 11 });
      expect(typeof put.request.body.entreprise.id).toBe('number');
      put.flush({ ...equipes[0], entreprise: { id: 11, nom: 'Sofrecom' } });
      http.expectOne(`${api}/all`).flush(equipes);
    });

    it('modifier une équipe sans entreprise envoie "entreprise": null explicitement', () => {
      createWith(equipes);
      Array.from(el.querySelectorAll('button')).filter(b => b.textContent?.includes('Modifier'))[1].click();
      render();

      button('Mettre à jour').click();

      const put = http.expectOne(`${api}/update`);
      expect(put.request.body).toEqual({ id: 2, nom: 'Beta', specialite: 'Backend', entreprise: null });
      put.flush(equipes[1]);
      http.expectOne(`${api}/all`).flush(equipes);
    });

    it('D6 association existante : le menu affiche l’entreprise actuelle de l’équipe', async () => {
      createWith(equipes);
      button('Modifier').click();
      await stabiliser();

      // Avant la correction : « Sélectionner » affiché (confirmé dans Edge), car [value] était
      // appliqué au <select> avant que @for n'ait créé les <option>.
      expect(selectionAffichee()).toBe('Esprit');
    });

    it('D6 aucune association : une équipe sans entreprise s’ouvre sur « Sélectionner »', async () => {
      createWith(equipes);
      Array.from(el.querySelectorAll('button')).filter(b => b.textContent?.includes('Modifier'))[1].click();
      await stabiliser();

      expect(selectionAffichee()).toBe(SELECTIONNER);
    });

    it('D6 passer d’une équipe à l’autre met à jour la sélection affichée', async () => {
      createWith(equipes);
      button('Modifier').click();
      await stabiliser();
      expect(selectionAffichee()).toBe('Esprit');

      button('Annuler').click();
      Array.from(el.querySelectorAll('button')).filter(b => b.textContent?.includes('Modifier'))[1].click();
      await stabiliser();
      expect(selectionAffichee()).toBe(SELECTIONNER);

      button('Ajouter').click();
      await stabiliser();
      expect(selectionAffichee()).toBe(SELECTIONNER);
    });
  });

  it('Annuler ferme le formulaire sans requête', () => {
    createWith(equipes);
    button('Ajouter').click();
    render();

    button('Annuler').click();
    render();

    expect(el.querySelector('.form-card')).toBeNull();
  });

  describe('suppression', () => {
    it('après confirmation : DELETE /delete/{id} puis rechargement', () => {
      const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(true);
      createWith(equipes);

      button('Supprimer').click();

      expect(confirmSpy).toHaveBeenCalledWith('Supprimer cette équipe ?');
      http.expectOne(`${api}/delete/1`).flush(null);
      http.expectOne(`${api}/all`).flush([equipes[1]]);
    });

    it('sans confirmation : aucune requête et liste inchangée', () => {
      const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(false);
      createWith(equipes);
      const lignesAvant = rows().map(r => r.textContent);

      button('Supprimer').click();
      render();

      expect(confirmSpy).toHaveBeenCalledOnce();
      expect(confirmSpy).toHaveBeenCalledWith('Supprimer cette équipe ?');
      http.expectNone(`${api}/delete/1`);
      expect(rows().map(r => r.textContent)).toEqual(lignesAvant);
      expect(rows()).toHaveLength(2);
      expect(rows()[0].textContent).toContain('Alpha');
    });
  });

  describe('échec d’enregistrement (D5)', () => {
    const message = () => el.querySelector<HTMLElement>('.form-error');
    const erreur500 = { status: 500, statusText: 'Server Error' };

    /** Ouvre le formulaire d'ajout, saisit une équipe et choisit l'entreprise Sofrecom (11). */
    async function ajouterAlpha() {
      createWith([]);
      button('Ajouter').click();
      await stabiliser();
      type(inputs()[0], 'Alpha');
      type(inputs()[1], 'DevOps');
      choose('Sofrecom');
    }

    it('erreur 500 : message compréhensible sans détail technique, formulaire, saisie et sélection conservés', async () => {
      const nonInterceptee = vi.fn();
      config.onUnhandledError = nonInterceptee; // espion local : doit rester inutilisé
      await ajouterAlpha();

      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush({ detail: 'org.hibernate.exception.ConstraintViolationException' }, erreur500);
      await nextMacrotask();
      await stabiliser();

      expect(message()?.textContent?.trim()).toBe(MESSAGE_GENERIQUE);
      expect(message()?.textContent).not.toContain('hibernate');
      expect(message()?.getAttribute('role')).toBe('alert');
      expect(el.querySelector('.form-card')).not.toBeNull();
      expect(inputs().map(i => i.value)).toEqual(['Alpha', 'DevOps']);
      expect(selectionAffichee()).toBe('Sofrecom');
      expect(nonInterceptee).not.toHaveBeenCalled();
    });

    it('erreur réseau : message de connexion, formulaire conservé', async () => {
      await ajouterAlpha();

      button('Enregistrer').click();
      http.expectOne(`${api}/add`).error(new ProgressEvent('error'));
      render();

      expect(message()?.textContent?.trim()).toBe(MESSAGE_RESEAU);
      expect(inputs()[0].value).toBe('Alpha');
    });

    it('erreur métier 404 (entreprise inconnue) : affiche le message explicite de l’API', async () => {
      await ajouterAlpha();

      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush(
        { status: 404, title: 'Ressource introuvable', detail: 'Entreprise introuvable : id=11' },
        { status: 404, statusText: 'Not Found' },
      );
      render();

      expect(message()?.textContent?.trim()).toBe('Entreprise introuvable : id=11');
      expect(el.querySelector('.form-title')?.textContent).toContain('Nouvelle Équipe');
      expect(inputs().map(i => i.value)).toEqual(['Alpha', 'DevOps']);
    });

    it('corriger puis réessayer : le message disparaît dès la nouvelle tentative, puis l’enregistrement réussit', async () => {
      await ajouterAlpha();
      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush(null, erreur500);
      render();
      expect(message()).not.toBeNull();

      choose('Esprit');
      button('Enregistrer').click();
      render();
      expect(message()).toBeNull();

      const nouvelEssai = http.expectOne(`${api}/add`);
      expect(nouvelEssai.request.body).toEqual({ nom: 'Alpha', specialite: 'DevOps', entreprise: { id: 10 } });
      nouvelEssai.flush({ id: 1, ...nouvelEssai.request.body });
      http.expectOne(`${api}/all`).flush([]);
      render();

      expect(el.querySelector('.form-card')).toBeNull();
      expect(message()).toBeNull();
    });

    it('Annuler efface le message : le formulaire rouvert ne l’affiche plus', async () => {
      await ajouterAlpha();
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
      createWith(equipes);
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
      createWith(equipes);
      button('Ajouter').click();
      render();

      expect(message()).toBeNull();
    });
  });
});
