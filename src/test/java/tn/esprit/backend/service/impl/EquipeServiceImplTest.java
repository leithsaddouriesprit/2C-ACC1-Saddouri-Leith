package tn.esprit.backend.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.dto.EntrepriseRef;
import tn.esprit.backend.dto.EquipeRequest;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.exception.RessourceIntrouvableException;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires du service Equipe : CRUD, recherche par entreprise
 * et affectations Equipe → Entreprise / Equipe → Projet.
 */
@ExtendWith(MockitoExtension.class)
class EquipeServiceImplTest {

    @Mock
    EquipeRepository equipeRepository;
    @Mock
    EntrepriseRepository entrepriseRepository;
    @Mock
    ProjetRepository projetRepository;

    @InjectMocks
    EquipeServiceImpl service;

    private Equipe equipe;
    private Entreprise entreprise;
    private Projet projet;

    @BeforeEach
    void setUp() {
        // new X() (et non le builder) : c'est ainsi que JPA et Jackson créent les entités,
        // avec des collections initialisées.
        equipe = new Equipe();
        equipe.setId(1L);
        equipe.setNom("Alpha");
        equipe.setSpecialite("DevOps");

        entreprise = new Entreprise();
        entreprise.setId(10L);
        entreprise.setNom("Esprit");

        projet = new Projet();
        projet.setId(20L);
        projet.setSujet("Pipeline CI/CD");
    }

    /** Requête telle que Jackson la construit, sans clé "entreprise" (entrepriseFournie() == false). */
    private static EquipeRequest requete(Long id) {
        EquipeRequest r = new EquipeRequest();
        r.setId(id);
        r.setNom("Alpha 2");
        r.setSpecialite("SRE");
        return r;
    }

    /** Même requête avec "entreprise": {"id": entrepriseId}, ou "entreprise": null si entrepriseId est null. */
    private static EquipeRequest requeteAvecEntreprise(Long id, Long entrepriseId) {
        EquipeRequest r = requete(id);
        r.setEntreprise(entrepriseId == null ? null : new EntrepriseRef(entrepriseId));
        return r;
    }

    /** save() renvoie l'entité qu'on lui passe, comme le ferait JPA. */
    private void saveRenvoieSonArgument() {
        when(equipeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("sans clé entreprise : crée une équipe sans entreprise, en ignorant un éventuel id")
        void add_withoutEntreprise() {
            saveRenvoieSonArgument();

            Equipe creee = service.addEquipe(requete(99L));

            assertThat(creee.getId()).isNull(); // la création ne réutilise jamais un id reçu
            assertThat(creee.getNom()).isEqualTo("Alpha 2");
            assertThat(creee.getSpecialite()).isEqualTo("SRE");
            assertThat(creee.getEntreprise()).isNull();
            assertThat(creee.getProjets()).isEmpty();
            verifyNoMoreInteractions(entrepriseRepository);
        }

        @Test
        @DisplayName("avec entreprise null : crée une équipe sans entreprise")
        void add_withNullEntreprise() {
            saveRenvoieSonArgument();

            assertThat(service.addEquipe(requeteAvecEntreprise(null, null)).getEntreprise()).isNull();
            verifyNoMoreInteractions(entrepriseRepository);
        }

        @Test
        @DisplayName("avec entreprise {id} : recherche l'entreprise et l'affecte")
        void add_withEntreprise() {
            when(entrepriseRepository.findById(10L)).thenReturn(Optional.of(entreprise));
            saveRenvoieSonArgument();

            assertThat(service.addEquipe(requeteAvecEntreprise(null, 10L)).getEntreprise()).isSameAs(entreprise);
        }

        @Test
        @DisplayName("entreprise inconnue : RessourceIntrouvableException, rien n'est créé")
        void add_unknownEntreprise() {
            when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());
            EquipeRequest r = requeteAvecEntreprise(null, 99L);

            assertThatThrownBy(() -> service.addEquipe(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Entreprise introuvable : id=99");
            verify(equipeRepository, never()).save(any());
        }

        @Test
        @DisplayName("entreprise sans id ({}) : RessourceIntrouvableException, rien n'est créé")
        void add_entrepriseWithoutId() {
            EquipeRequest r = requete(null);
            r.setEntreprise(new EntrepriseRef(null));

            assertThatThrownBy(() -> service.addEquipe(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Entreprise introuvable : id=null");
            verify(equipeRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("CRUD et recherche")
    class Crud {

        @Test
        @DisplayName("deleteEquipe supprime par identifiant")
        void deleteEquipe_deletesById() {
            service.deleteEquipe(1L);

            verify(equipeRepository).deleteById(1L);
            verifyNoMoreInteractions(equipeRepository, entrepriseRepository, projetRepository);
        }

        @Test
        @DisplayName("getEquipeById renvoie l'équipe trouvée, ou null si inconnue (contrat actuel)")
        void getEquipeById_foundOrNull() {
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            when(equipeRepository.findById(99L)).thenReturn(Optional.empty());

            assertThat(service.getEquipeById(1L)).isSameAs(equipe);
            assertThat(service.getEquipeById(99L)).isNull();
        }

        @Test
        @DisplayName("getAllEquipes renvoie toutes les équipes")
        void getAllEquipes_returnsAll() {
            when(equipeRepository.findAll()).thenReturn(List.of(equipe));

            assertThat(service.getAllEquipes()).containsExactly(equipe);
        }

        @Test
        @DisplayName("getEquipesByEntreprise délègue à findByEntrepriseId")
        void getEquipesByEntreprise_delegatesToRepository() {
            when(equipeRepository.findByEntrepriseId(10L)).thenReturn(List.of(equipe));

            assertThat(service.getEquipesByEntreprise(10L)).containsExactly(equipe);
            verify(equipeRepository).findByEntrepriseId(10L);
        }
    }

    @Nested
    @DisplayName("Modification (D2 et contrat d'association)")
    class Modification {

        @BeforeEach
        void equipeExistanteAvecEntrepriseEtProjet() {
            equipe.getProjets().add(projet);
            equipe.setEntreprise(entreprise);
        }

        @Test
        @DisplayName("sans clé entreprise : copie nom et spécialité, conserve l'entreprise et les projets")
        void update_entrepriseAbsente_keepsEntreprise() {
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            saveRenvoieSonArgument();

            Equipe modifiee = service.updateEquipe(requete(1L));

            assertThat(modifiee).isSameAs(equipe); // c'est l'équipe existante qui est modifiée
            assertThat(modifiee.getNom()).isEqualTo("Alpha 2");
            assertThat(modifiee.getSpecialite()).isEqualTo("SRE");
            assertThat(modifiee.getEntreprise()).isSameAs(entreprise);
            assertThat(modifiee.getProjets()).containsExactly(projet);
            verifyNoMoreInteractions(entrepriseRepository);
        }

        @Test
        @DisplayName("entreprise null : dissocie l'entreprise et conserve les projets")
        void update_entrepriseNull_dissociates() {
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            saveRenvoieSonArgument();

            Equipe modifiee = service.updateEquipe(requeteAvecEntreprise(1L, null));

            assertThat(modifiee.getEntreprise()).isNull();
            assertThat(modifiee.getProjets()).containsExactly(projet);
        }

        @Test
        @DisplayName("autre entreprise {id} : affecte l'entité chargée et conserve les projets")
        void update_autreEntreprise_changesEntreprise() {
            Entreprise autre = new Entreprise();
            autre.setId(11L);
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            when(entrepriseRepository.findById(11L)).thenReturn(Optional.of(autre));
            saveRenvoieSonArgument();

            Equipe modifiee = service.updateEquipe(requeteAvecEntreprise(1L, 11L));

            assertThat(modifiee.getEntreprise()).isSameAs(autre);
            assertThat(modifiee.getProjets()).containsExactly(projet);
        }

        @Test
        @DisplayName("entreprise inconnue : RessourceIntrouvableException, équipe inchangée et non enregistrée")
        void update_unknownEntreprise_changesNothing() {
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());
            EquipeRequest r = requeteAvecEntreprise(1L, 99L);

            assertThatThrownBy(() -> service.updateEquipe(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Entreprise introuvable : id=99");

            assertThat(equipe.getNom()).isEqualTo("Alpha");
            assertThat(equipe.getSpecialite()).isEqualTo("DevOps");
            assertThat(equipe.getEntreprise()).isSameAs(entreprise);
            assertThat(equipe.getProjets()).containsExactly(projet);
            verify(equipeRepository, never()).save(any());
        }

        @Test
        @DisplayName("entreprise sans id ({}) : RessourceIntrouvableException, équipe non enregistrée")
        void update_entrepriseWithoutId() {
            EquipeRequest r = requete(1L);
            r.setEntreprise(new EntrepriseRef(null));
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));

            assertThatThrownBy(() -> service.updateEquipe(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Entreprise introuvable : id=null");
            assertThat(equipe.getEntreprise()).isSameAs(entreprise);
            verify(equipeRepository, never()).save(any());
        }

        @Test
        @DisplayName("équipe inconnue : RessourceIntrouvableException, rien n'est enregistré")
        void update_unknownEquipe() {
            when(equipeRepository.findById(99L)).thenReturn(Optional.empty());
            EquipeRequest r = requete(99L);

            assertThatThrownBy(() -> service.updateEquipe(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Equipe introuvable : id=99");
            verify(equipeRepository, never()).save(any());
        }

        @Test
        @DisplayName("requête sans id : RessourceIntrouvableException, aucun accès au repository")
        void update_withoutId() {
            EquipeRequest r = requete(null);

            assertThatThrownBy(() -> service.updateEquipe(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Equipe introuvable : id=null");
            verifyNoMoreInteractions(equipeRepository, entrepriseRepository);
        }
    }

    @Nested
    @DisplayName("Affectation à une entreprise")
    class AssignEntreprise {

        @Test
        @DisplayName("relie l'équipe à l'entreprise puis l'enregistre")
        void assignsAndSaves() {
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            when(entrepriseRepository.findById(10L)).thenReturn(Optional.of(entreprise));
            when(equipeRepository.save(equipe)).thenReturn(equipe);

            Equipe result = service.assignEquipeToEntreprise(1L, 10L);

            assertThat(result.getEntreprise()).isSameAs(entreprise);
            verify(equipeRepository).save(equipe);
        }

        @Test
        @DisplayName("remplace une entreprise déjà affectée")
        void replacesExistingEntreprise() {
            Entreprise ancienne = new Entreprise();
            ancienne.setId(11L);
            equipe.setEntreprise(ancienne);
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            when(entrepriseRepository.findById(10L)).thenReturn(Optional.of(entreprise));
            when(equipeRepository.save(equipe)).thenReturn(equipe);

            assertThat(service.assignEquipeToEntreprise(1L, 10L).getEntreprise()).isSameAs(entreprise);
        }

        @Test
        @DisplayName("D4a – entreprise inconnue : RessourceIntrouvableException, équipe ni modifiée ni enregistrée")
        void assignEntreprise_unknownEntreprise_throwsWithoutSaving() {
            equipe.setEntreprise(entreprise);
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.assignEquipeToEntreprise(1L, 99L))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Entreprise introuvable : id=99");

            assertThat(equipe.getEntreprise()).isSameAs(entreprise); // lien d'origine conservé
            verify(equipeRepository, never()).save(any());
        }

        @Test
        @DisplayName("D4b – équipe inconnue : RessourceIntrouvableException, rien n'est enregistré")
        void assignEntreprise_unknownEquipe_throwsWithoutSaving() {
            // Seule la recherche de l'équipe est programmée : le service s'arrête avant
            // de chercher l'entreprise (le mock renverrait sinon Optional.empty()).
            when(equipeRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.assignEquipeToEntreprise(99L, 10L))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Equipe introuvable : id=99");

            verify(equipeRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Affectation à un projet")
    class AssignProjet {

        @Test
        @DisplayName("ajoute le projet à l'équipe puis l'enregistre")
        void addsProjetAndSaves() {
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            when(projetRepository.findById(20L)).thenReturn(Optional.of(projet));
            when(equipeRepository.save(equipe)).thenReturn(equipe);

            Equipe result = service.assignEquipeToProjet(1L, 20L);

            assertThat(result.getProjets()).containsExactly(projet);
            verify(equipeRepository).save(equipe);
        }

        @Test
        @DisplayName("conserve les projets déjà affectés")
        void keepsExistingProjets() {
            Projet existant = new Projet();
            existant.setId(21L);
            equipe.getProjets().add(existant);
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            when(projetRepository.findById(20L)).thenReturn(Optional.of(projet));
            when(equipeRepository.save(equipe)).thenReturn(equipe);

            assertThat(service.assignEquipeToProjet(1L, 20L).getProjets()).containsExactly(existant, projet);
        }

        @Test
        @DisplayName("D4c – projet inconnu : RessourceIntrouvableException, liste des projets inchangée")
        void assignProjet_unknownProjet_throwsWithoutSaving() {
            Projet existant = new Projet();
            existant.setId(21L);
            equipe.getProjets().add(existant);
            when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
            when(projetRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.assignEquipeToProjet(1L, 99L))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Projet introuvable : id=99");

            assertThat(equipe.getProjets()).containsExactly(existant); // ni null ajouté, ni projet perdu
            verify(equipeRepository, never()).save(any());
        }

        @Test
        @DisplayName("D4d – équipe inconnue : RessourceIntrouvableException, rien n'est enregistré")
        void assignProjet_unknownEquipe_throwsWithoutSaving() {
            when(equipeRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.assignEquipeToProjet(99L, 20L))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Equipe introuvable : id=99");

            verify(equipeRepository, never()).save(any());
        }
    }
}
