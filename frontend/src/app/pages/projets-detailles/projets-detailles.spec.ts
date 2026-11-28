import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { config } from 'rxjs';
import { ProjetsDetaillesComponent } from './projets-detailles';
import { ProjetDetaille } from '../../models/projet-detaille.model';
import { Projet } from '../../models/projet.model';
import { MESSAGE_GENERIQUE, MESSAGE_RESEAU } from '../../utils/message-erreur';

const nextMacrotask = () => new Promise(resolve => setTimeout(resolve));

describe('ProjetsDetaillesComponent', () => {
  const api = 'http://localhost:8082/projet-detaille';
  const projetsApi = 'http://localhost:8082/projet';
  const projets: Projet[] = [
    { id: 20, sujet: 'Pipeline CI/CD' },
    { id: 21, sujet: 'Supervision' },
  ];
  const details: ProjetDetaille[] = [
    { id: 1, description: 'Mise en place de Jenkins', technologie: 'Jenkins', coutProvisoire: 1500.5, dateDebut: '2026-01-15', projet: { id: 20 } },
    { id: 2, description: 'Tableaux de bord', technologie: 'Grafana', coutProvisoire: 800, dateDebut: '2026-02-01' },
  ];

  let fixture: ComponentFixture<ProjetsDetaillesComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find(b => b.textContent?.includes(label)) as HTMLButtonElement;
  /** Ordre du formulaire : description, technologie, coût, date. */
  const inputs = () => Array.from(el.querySelectorAll<HTMLInputElement>('.form-card input'));
  const select = () => el.querySelector<HTMLSelectElement>('.form-card select')!;
  const type = (input: HTMLInputElement, value: string) => {
    input.value = value;
    input.dispatchEvent(new Event('input'));
  };
  const SELECTIONNER = '-- Sélectionner un projet --';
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

  function createWith(list: ProjetDetaille[]) {
    fixture = TestBed.createComponent(ProjetsDetaillesComponent);
    el = fixture.nativeElement;
    render();
    http.expectOne(`${api}/all`).flush(list);
    http.expectOne(`${projetsApi}/all`).flush(projets);
    render();
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [ProjetsDetaillesComponent],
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
    it('affiche description, technologie, coût formaté et date', () => {
      createWith(details);

      expect(rows()).toHaveLength(2);
      const cells = Array.from(rows()[0].children).map(c => c.textContent?.trim());
      expect(cells[1]).toBe('Mise en place de Jenkins');
      expect(cells[2]).toBe('Jenkins');
      expect(cells[3]).toBe('1,500.5 DT'); // DecimalPipe, locale par défaut en-US
      expect(cells[4]).toBe('2026-01-15');
    });

    it('affiche l’état vide si la liste est vide', () => {
      createWith([]);

      expect(el.querySelector('.empty')?.textContent).toContain('Aucun projet détaillé enregistré');
    });

    it('propose les projets chargés dans le menu déroulant', async () => {
      createWith([]);
      button('Ajouter').click();
      await stabiliser();

      expect(Array.from(select().options).map(o => o.textContent?.trim())).toEqual([SELECTIONNER, 'Pipeline CI/CD', 'Supervision']);
    });
  });

  describe('ajout', () => {
    it('ouvre un formulaire initialisé (coût 0, date vide, « Sélectionner » affiché)', async () => {
      createWith([]);
      button('Ajouter').click();
      await stabiliser();

      expect(el.querySelector('.form-title')?.textContent).toContain('Nouveau Projet Détaillé');
      expect(inputs().map(i => i.value)).toEqual(['', '', '0', '']);
      expect(selectionAffichee()).toBe(SELECTIONNER);
    });

    it('convertit le coût en nombre et envoie le projet choisi dans POST /add', async () => {
      createWith([]);
      button('Ajouter').click();
      await stabiliser(); // comme dans le navigateur : le formulaire est affiché avant tout choix
      const [description, technologie, cout, date] = inputs();
      type(description, 'Mise en place de Jenkins');
      type(technologie, 'Jenkins');
      type(cout, '1500.5');
      type(date, '2026-01-15');
      choose('Pipeline CI/CD');

      button('Enregistrer').click();

      const post = http.expectOne(`${api}/add`);
      expect(post.request.method).toBe('POST');
      expect(post.request.body).toEqual({
        description: 'Mise en place de Jenkins',
        technologie: 'Jenkins',
        coutProvisoire: 1500.5,
        dateDebut: '2026-01-15',
        projet: { id: 20 },
      });
      expect(typeof post.request.body.coutProvisoire).toBe('number');
      post.flush({ id: 1 });
      http.expectOne(`${api}/all`).flush([]);
      render();
      expect(el.querySelector('.form-card')).toBeNull();
    });

    it('sans projet choisi : envoie "projet": null (aucun projet, demande explicite)', () => {
      createWith([]);
      button('Ajouter').click();
      render();

      button('Enregistrer').click();

      const post = http.expectOne(`${api}/add`);
      expect(post.request.body.projet).toBeNull();
      // Contrairement à undefined, null est conservé par JSON.stringify : le backend le reçoit.
      expect(JSON.stringify(post.request.body)).toContain('"projet":null');
      post.flush({ id: 2 });
      http.expectOne(`${api}/all`).flush([]);
    });
  });

  describe('modification', () => {
    it('pré-remplit les champs et envoie PUT /update en conservant le projet reçu', () => {
      createWith(details);
      button('Modifier').click();
      render();

      expect(el.querySelector('.form-title')?.textContent).toContain('Modifier Projet Détaillé');
      expect(inputs().map(i => i.value)).toEqual(['Mise en place de Jenkins', 'Jenkins', '1500.5', '2026-01-15']);

      type(inputs()[2], '2000');
      button('Mettre à jour').click();

      const put = http.expectOne(`${api}/update`);
      expect(put.request.method).toBe('PUT');
      expect(put.request.body).toEqual({ ...details[0], coutProvisoire: 2000, projet: { id: 20 } });
      put.flush(details[0]);
      http.expectOne(`${api}/all`).flush(details);
    });

    it('D6 association existante : le menu affiche le projet actuel du détail', async () => {
      createWith(details);
      button('Modifier').click();
      await stabiliser();

      // Même cause que dans equipes.spec.ts (confirmée dans Edge sur la page Équipes) :
      // [value] était appliqué au <select> avant que @for n'ait créé les <option>.
      expect(selectionAffichee()).toBe('Pipeline CI/CD');
    });

    it('D6 dissociation : revenir sur « Sélectionner » l’affiche et envoie "projet": null', async () => {
      createWith(details);
      button('Modifier').click();
      await stabiliser();
      choose(SELECTIONNER);
      await stabiliser();
      expect(selectionAffichee()).toBe(SELECTIONNER);

      button('Mettre à jour').click();

      const put = http.expectOne(`${api}/update`);
      expect(put.request.body.projet).toBeNull();
      put.flush({ ...details[0], projet: null });
      http.expectOne(`${api}/all`).flush(details);
    });

    it('D6 changement : choisir un autre projet l’affiche et envoie son identifiant numérique', async () => {
      createWith(details);
      button('Modifier').click();
      await stabiliser();
      choose('Supervision');
      await stabiliser();
      expect(selectionAffichee()).toBe('Supervision');

      button('Mettre à jour').click();

      const put = http.expectOne(`${api}/update`);
      expect(put.request.body.projet).toEqual({ id: 21 });
      expect(typeof put.request.body.projet.id).toBe('number');
      put.flush({ ...details[0], projet: { id: 21, sujet: 'Supervision' } });
      http.expectOne(`${api}/all`).flush(details);
    });

    it('D6 aucune association : un détail reçu sans projet s’ouvre sur « Sélectionner »', async () => {
      createWith(details);
      Array.from(el.querySelectorAll('button')).filter(b => b.textContent?.includes('Modifier'))[1].click();
      await stabiliser();

      expect(selectionAffichee()).toBe(SELECTIONNER);
    });

    it('D6 passer d’un détail à l’autre met à jour la sélection affichée', async () => {
      createWith(details);
      button('Modifier').click();
      await stabiliser();
      expect(selectionAffichee()).toBe('Pipeline CI/CD');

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
    createWith(details);
    button('Ajouter').click();
    render();

    button('Annuler').click();
    render();

    expect(el.querySelector('.form-card')).toBeNull();
  });

  describe('suppression', () => {
    it('après confirmation : DELETE /delete/{id} puis rechargement', () => {
      const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(true);
      createWith(details);

      button('Supprimer').click();

      expect(confirmSpy).toHaveBeenCalledWith('Supprimer ce projet détaillé ?');
      http.expectOne(`${api}/delete/1`).flush(null);
      http.expectOne(`${api}/all`).flush([details[1]]);
    });

    it('sans confirmation : aucune requête et liste inchangée', () => {
      const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(false);
      createWith(details);
      const lignesAvant = rows().map(r => r.textContent);

      button('Supprimer').click();
      render();

      expect(confirmSpy).toHaveBeenCalledOnce();
      expect(confirmSpy).toHaveBeenCalledWith('Supprimer ce projet détaillé ?');
      http.expectNone(`${api}/delete/1`);
      expect(rows().map(r => r.textContent)).toEqual(lignesAvant);
      expect(rows()).toHaveLength(2);
      expect(rows()[0].textContent).toContain('Mise en place de Jenkins');
    });
  });

  describe('échec d’enregistrement (D5)', () => {
    const message = () => el.querySelector<HTMLElement>('.form-error');
    const erreur500 = { status: 500, statusText: 'Server Error' };
    const saisie = ['Mise en place de Jenkins', 'Jenkins', '1500.5', '2026-01-15'];

    /** Ouvre le formulaire d'ajout, saisit les quatre champs et choisit le projet « Pipeline CI/CD » (20). */
    async function ajouterJenkins() {
      createWith([]);
      button('Ajouter').click();
      await stabiliser();
      inputs().forEach((input, i) => type(input, saisie[i]));
      choose('Pipeline CI/CD');
    }

    it('erreur 500 : message compréhensible sans détail technique, formulaire, saisie et sélection conservés', async () => {
      const nonInterceptee = vi.fn();
      config.onUnhandledError = nonInterceptee; // espion local : doit rester inutilisé
      await ajouterJenkins();

      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush({ detail: 'SQLGrammarException: table projets_detailles' }, erreur500);
      await nextMacrotask();
      await stabiliser();

      expect(message()?.textContent?.trim()).toBe(MESSAGE_GENERIQUE);
      expect(message()?.textContent).not.toContain('SQL');
      expect(message()?.getAttribute('role')).toBe('alert');
      expect(el.querySelector('.form-card')).not.toBeNull();
      expect(inputs().map(i => i.value)).toEqual(saisie);
      expect(selectionAffichee()).toBe('Pipeline CI/CD');
      expect(nonInterceptee).not.toHaveBeenCalled();
    });

    it('erreur réseau : message de connexion, formulaire conservé', async () => {
      await ajouterJenkins();

      button('Enregistrer').click();
      http.expectOne(`${api}/add`).error(new ProgressEvent('error'));
      render();

      expect(message()?.textContent?.trim()).toBe(MESSAGE_RESEAU);
      expect(inputs().map(i => i.value)).toEqual(saisie);
    });

    it('erreur métier 404 en modification (projet inconnu) : message de l’API, sélection conservée', async () => {
      createWith(details);
      button('Modifier').click();
      await stabiliser();
      choose('Supervision');

      button('Mettre à jour').click();
      http.expectOne(`${api}/update`).flush(
        { status: 404, title: 'Ressource introuvable', detail: 'Projet introuvable : id=21' },
        { status: 404, statusText: 'Not Found' },
      );
      await stabiliser();

      expect(message()?.textContent?.trim()).toBe('Projet introuvable : id=21');
      expect(el.querySelector('.form-title')?.textContent).toContain('Modifier Projet Détaillé');
      expect(inputs().map(i => i.value)).toEqual(saisie);
      expect(selectionAffichee()).toBe('Supervision');
    });

    it('corriger puis réessayer : le message disparaît dès la nouvelle tentative, puis l’enregistrement réussit', async () => {
      await ajouterJenkins();
      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush(null, erreur500);
      render();
      expect(message()).not.toBeNull();

      type(inputs()[2], '1200');
      button('Enregistrer').click();
      render();
      expect(message()).toBeNull();

      const nouvelEssai = http.expectOne(`${api}/add`);
      expect(nouvelEssai.request.body).toEqual({
        description: 'Mise en place de Jenkins', technologie: 'Jenkins',
        coutProvisoire: 1200, dateDebut: '2026-01-15', projet: { id: 20 },
      });
      nouvelEssai.flush({ id: 1, ...nouvelEssai.request.body });
      http.expectOne(`${api}/all`).flush([]);
      render();

      expect(el.querySelector('.form-card')).toBeNull();
      expect(message()).toBeNull();
    });

    it('Annuler efface le message : le formulaire rouvert ne l’affiche plus', async () => {
      await ajouterJenkins();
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
      createWith(details);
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
      createWith(details);
      button('Ajouter').click();
      render();

      expect(message()).toBeNull();
    });
  });
});
