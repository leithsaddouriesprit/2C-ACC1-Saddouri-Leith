import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { config } from 'rxjs';
import { ProjetsComponent } from './projets';
import { Projet } from '../../models/projet.model';
import { MESSAGE_GENERIQUE, MESSAGE_RESEAU } from '../../utils/message-erreur';

const nextMacrotask = () => new Promise(resolve => setTimeout(resolve));

describe('ProjetsComponent', () => {
  const api = 'http://localhost:8082/projet';
  const data: Projet[] = [
    { id: 1, sujet: 'Pipeline CI/CD' },
    { id: 2, sujet: 'Supervision' },
  ];

  let fixture: ComponentFixture<ProjetsComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find(b => b.textContent?.includes(label)) as HTMLButtonElement;
  const sujetInput = () => el.querySelector<HTMLInputElement>('.form-card input')!;
  const type = (input: HTMLInputElement, value: string) => {
    input.value = value;
    input.dispatchEvent(new Event('input'));
  };
  const rows = () => Array.from(el.querySelectorAll('tbody tr'));
  const render = () => fixture.detectChanges();

  function createWith(list: Projet[]) {
    fixture = TestBed.createComponent(ProjetsComponent);
    el = fixture.nativeElement;
    render();
    http.expectOne(`${api}/all`).flush(list);
    render();
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [ProjetsComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    vi.restoreAllMocks();
    config.onUnhandledError = null;
  });

  it('affiche une ligne par projet reçu', () => {
    createWith(data);

    expect(rows()).toHaveLength(2);
    expect(rows()[1].textContent).toContain('Supervision');
  });

  it('affiche l’état vide si la liste est vide', () => {
    createWith([]);

    expect(el.querySelector('.empty')?.textContent).toContain('Aucun projet enregistré');
  });

  it('ajout : ouvre un formulaire vide, envoie POST /add puis recharge et ferme', () => {
    createWith([]);
    button('Ajouter').click();
    render();
    expect(el.querySelector('.form-title')?.textContent).toContain('Nouveau Projet');
    expect(sujetInput().value).toBe('');

    type(sujetInput(), 'Pipeline CI/CD');
    button('Enregistrer').click();

    const post = http.expectOne(`${api}/add`);
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual({ sujet: 'Pipeline CI/CD' });
    post.flush({ id: 1, sujet: 'Pipeline CI/CD' });
    http.expectOne(`${api}/all`).flush([data[0]]);
    render();

    expect(el.querySelector('.form-card')).toBeNull();
  });

  it('modification : pré-remplit puis envoie PUT /update avec l’identifiant', () => {
    createWith(data);
    button('Modifier').click();
    render();
    expect(el.querySelector('.form-title')?.textContent).toContain('Modifier Projet');
    expect(sujetInput().value).toBe('Pipeline CI/CD');

    type(sujetInput(), 'CI/CD v2');
    button('Mettre à jour').click();

    const put = http.expectOne(`${api}/update`);
    expect(put.request.method).toBe('PUT');
    expect(put.request.body).toEqual({ id: 1, sujet: 'CI/CD v2' });
    put.flush({ id: 1, sujet: 'CI/CD v2' });
    http.expectOne(`${api}/all`).flush(data);
  });

  it('Annuler ferme le formulaire sans requête', () => {
    createWith(data);
    button('Ajouter').click();
    render();

    button('Annuler').click();
    render();

    expect(el.querySelector('.form-card')).toBeNull();
  });

  it('suppression confirmée : DELETE /delete/{id} puis rechargement', () => {
    const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(true);
    createWith(data);

    button('Supprimer').click();

    expect(confirmSpy).toHaveBeenCalledWith('Supprimer ce projet ?');
    http.expectOne(`${api}/delete/1`).flush(null);
    http.expectOne(`${api}/all`).flush([data[1]]);
  });

  it('suppression refusée : aucune requête et liste inchangée', () => {
    const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(false);
    createWith(data);
    const lignesAvant = rows().map(r => r.textContent);

    button('Supprimer').click();
    render();

    expect(confirmSpy).toHaveBeenCalledOnce();
    expect(confirmSpy).toHaveBeenCalledWith('Supprimer ce projet ?');
    http.expectNone(`${api}/delete/1`);
    expect(rows().map(r => r.textContent)).toEqual(lignesAvant);
    expect(rows()).toHaveLength(2);
    expect(rows()[0].textContent).toContain('Pipeline CI/CD');
  });

  describe('échec d’enregistrement (D5)', () => {
    const message = () => el.querySelector<HTMLElement>('.form-error');
    const erreur500 = { status: 500, statusText: 'Server Error' };

    /** Ouvre le formulaire d'ajout et saisit un sujet. */
    function ajouterCiCd() {
      createWith([]);
      button('Ajouter').click();
      render();
      type(sujetInput(), 'Pipeline CI/CD');
    }

    it('erreur 500 : message compréhensible sans détail technique, formulaire et saisie conservés', async () => {
      const nonInterceptee = vi.fn();
      config.onUnhandledError = nonInterceptee; // espion local : doit rester inutilisé
      ajouterCiCd();

      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush({ detail: 'java.sql.SQLException: Connection refused' }, erreur500);
      await nextMacrotask();
      render();

      expect(message()?.textContent?.trim()).toBe(MESSAGE_GENERIQUE);
      expect(message()?.textContent).not.toContain('SQLException');
      expect(message()?.getAttribute('role')).toBe('alert');
      expect(el.querySelector('.form-card')).not.toBeNull();
      expect(sujetInput().value).toBe('Pipeline CI/CD');
      expect(nonInterceptee).not.toHaveBeenCalled();
    });

    it('erreur réseau : message de connexion, formulaire conservé', () => {
      ajouterCiCd();

      button('Enregistrer').click();
      http.expectOne(`${api}/add`).error(new ProgressEvent('error'));
      render();

      expect(message()?.textContent?.trim()).toBe(MESSAGE_RESEAU);
      expect(sujetInput().value).toBe('Pipeline CI/CD');
    });

    it('erreur métier 404 en modification : affiche le message explicite de l’API', () => {
      createWith(data);
      button('Modifier').click();
      render();
      type(sujetInput(), 'CI/CD v2');

      button('Mettre à jour').click();
      http.expectOne(`${api}/update`).flush(
        { status: 404, title: 'Ressource introuvable', detail: 'Projet introuvable : id=1' },
        { status: 404, statusText: 'Not Found' },
      );
      render();

      expect(message()?.textContent?.trim()).toBe('Projet introuvable : id=1');
      expect(el.querySelector('.form-title')?.textContent).toContain('Modifier Projet');
      expect(sujetInput().value).toBe('CI/CD v2');
    });

    it('corriger puis réessayer : le message disparaît dès la nouvelle tentative, puis l’enregistrement réussit', () => {
      ajouterCiCd();
      button('Enregistrer').click();
      http.expectOne(`${api}/add`).flush(null, erreur500);
      render();
      expect(message()).not.toBeNull();

      type(sujetInput(), 'Pipeline CI/CD v2');
      button('Enregistrer').click();
      render();
      expect(message()).toBeNull();

      const nouvelEssai = http.expectOne(`${api}/add`);
      expect(nouvelEssai.request.body).toEqual({ sujet: 'Pipeline CI/CD v2' });
      nouvelEssai.flush({ id: 1, sujet: 'Pipeline CI/CD v2' });
      http.expectOne(`${api}/all`).flush([{ id: 1, sujet: 'Pipeline CI/CD v2' }]);
      render();

      expect(el.querySelector('.form-card')).toBeNull();
      expect(message()).toBeNull();
      expect(rows()).toHaveLength(1);
    });

    it('Annuler efface le message : le formulaire rouvert ne l’affiche plus', () => {
      ajouterCiCd();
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
