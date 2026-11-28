package tn.esprit.backend.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.dto.ProjetDetailleRequest;
import tn.esprit.backend.dto.ProjetRef;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.exception.RessourceIntrouvableException;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;

import java.time.LocalDate;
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
 * Tests unitaires du service ProjetDetaille : CRUD, recherche par projet
 * et affectation ProjetDetaille → Projet.
 */
@ExtendWith(MockitoExtension.class)
class ProjetDetailleServiceImplTest {

    @Mock
    ProjetDetailleRepository projetDetailleRepository;
    @Mock
    ProjetRepository projetRepository;

    @InjectMocks
    ProjetDetailleServiceImpl service;

    private ProjetDetaille detail;
    private Projet projet;

    @BeforeEach
    void setUp() {
        detail = new ProjetDetaille();
        detail.setId(1L);
        detail.setDescription("Mise en place de Jenkins");
        detail.setTechnologie("Jenkins");
        detail.setCoutProvisoire(1500.5);
        detail.setDateDebut(LocalDate.of(2026, 1, 15));

        projet = new Projet();
        projet.setId(20L);
        projet.setSujet("Pipeline CI/CD");
    }

    /** Requête telle que Jackson la construit, sans champ "projet" (projetFourni() == false). */
    private static ProjetDetailleRequest requete(Long id) {
        ProjetDetailleRequest r = new ProjetDetailleRequest();
        r.setId(id);
        r.setDescription("Supervision Jenkins");
        r.setTechnologie("Prometheus");
        r.setCoutProvisoire(2000.0);
        r.setDateDebut(LocalDate.of(2026, 3, 1));
        return r;
    }

    /** save() renvoie l'entité qu'on lui passe, comme le ferait JPA. */
    private void saveRenvoieSonArgument() {
        when(projetDetailleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Nested
    @DisplayName("Création (D1)")
    class Creation {

        @Test
        @DisplayName("sans projet : crée un détail sans lien, en ignorant un éventuel id")
        void add_withoutProjet() {
            saveRenvoieSonArgument();

            ProjetDetaille cree = service.addProjetDetaille(requete(99L));

            assertThat(cree.getId()).isNull(); // la création ne réutilise jamais un id reçu
            assertThat(cree.getTechnologie()).isEqualTo("Prometheus");
            assertThat(cree.getCoutProvisoire()).isEqualTo(2000.0);
            assertThat(cree.getDateDebut()).isEqualTo(LocalDate.of(2026, 3, 1));
            assertThat(cree.getProjet()).isNull();
            verifyNoMoreInteractions(projetRepository);
        }

        @Test
        @DisplayName("avec projet {id} : recherche le projet et l'associe")
        void add_withProjet() {
            ProjetDetailleRequest r = requete(null);
            r.setProjet(new ProjetRef(20L));
            when(projetRepository.findById(20L)).thenReturn(Optional.of(projet));
            saveRenvoieSonArgument();

            assertThat(service.addProjetDetaille(r).getProjet()).isSameAs(projet);
        }

        @Test
        @DisplayName("avec projet null : crée un détail sans lien")
        void add_withNullProjet() {
            ProjetDetailleRequest r = requete(null);
            r.setProjet(null);
            saveRenvoieSonArgument();

            assertThat(service.addProjetDetaille(r).getProjet()).isNull();
        }

        @Test
        @DisplayName("projet inconnu : RessourceIntrouvableException, rien n'est créé")
        void add_unknownProjet() {
            ProjetDetailleRequest r = requete(null);
            r.setProjet(new ProjetRef(99L));
            when(projetRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.addProjetDetaille(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Projet introuvable : id=99");
            verify(projetDetailleRepository, never()).save(any());
        }

        @Test
        @DisplayName("projet sans id ({}) : RessourceIntrouvableException, rien n'est créé")
        void add_projetWithoutId() {
            ProjetDetailleRequest r = requete(null);
            r.setProjet(new ProjetRef(null));

            assertThatThrownBy(() -> service.addProjetDetaille(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Projet introuvable : id=null");
            verify(projetDetailleRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Modification (D3)")
    class Modification {

        @BeforeEach
        void detailExistantAvecProjet() {
            detail.setProjet(projet);
        }

        @Test
        @DisplayName("projet absent de la requête : copie les champs et conserve le projet actuel")
        void update_projetAbsent_keepsProjet() {
            when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(detail));
            saveRenvoieSonArgument();

            ProjetDetaille modifie = service.updateProjetDetaille(requete(1L));

            assertThat(modifie).isSameAs(detail); // c'est l'entité existante qui est modifiée
            assertThat(modifie.getDescription()).isEqualTo("Supervision Jenkins");
            assertThat(modifie.getTechnologie()).isEqualTo("Prometheus");
            assertThat(modifie.getCoutProvisoire()).isEqualTo(2000.0);
            assertThat(modifie.getDateDebut()).isEqualTo(LocalDate.of(2026, 3, 1));
            assertThat(modifie.getProjet()).isSameAs(projet);
            verifyNoMoreInteractions(projetRepository);
        }

        @Test
        @DisplayName("projet null : dissocie le détail")
        void update_projetNull_dissociates() {
            ProjetDetailleRequest r = requete(1L);
            r.setProjet(null);
            when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(detail));
            saveRenvoieSonArgument();

            assertThat(service.updateProjetDetaille(r).getProjet()).isNull();
        }

        @Test
        @DisplayName("autre projet {id} : associe le nouveau projet")
        void update_otherProjet_reassociates() {
            Projet autre = new Projet();
            autre.setId(21L);
            ProjetDetailleRequest r = requete(1L);
            r.setProjet(new ProjetRef(21L));
            when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(detail));
            when(projetRepository.findById(21L)).thenReturn(Optional.of(autre));
            saveRenvoieSonArgument();

            assertThat(service.updateProjetDetaille(r).getProjet()).isSameAs(autre);
        }

        @Test
        @DisplayName("projet inconnu : RessourceIntrouvableException, détail inchangé et non enregistré")
        void update_unknownProjet_changesNothing() {
            ProjetDetailleRequest r = requete(1L);
            r.setProjet(new ProjetRef(99L));
            when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(detail));
            when(projetRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.updateProjetDetaille(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Projet introuvable : id=99");

            // Ni le lien ni les autres champs n'ont été touchés.
            assertThat(detail.getProjet()).isSameAs(projet);
            assertThat(detail.getTechnologie()).isEqualTo("Jenkins");
            verify(projetDetailleRepository, never()).save(any());
        }

        @Test
        @DisplayName("détail inconnu : RessourceIntrouvableException, rien n'est enregistré")
        void update_unknownDetail() {
            when(projetDetailleRepository.findById(99L)).thenReturn(Optional.empty());
            ProjetDetailleRequest r = requete(99L);

            assertThatThrownBy(() -> service.updateProjetDetaille(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("ProjetDetaille introuvable : id=99");
            verify(projetDetailleRepository, never()).save(any());
        }

        @Test
        @DisplayName("requête sans id : RessourceIntrouvableException, aucun accès au repository")
        void update_withoutId() {
            ProjetDetailleRequest r = requete(null);

            assertThatThrownBy(() -> service.updateProjetDetaille(r))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("ProjetDetaille introuvable : id=null");
            verifyNoMoreInteractions(projetDetailleRepository, projetRepository);
        }
    }

    @Nested
    @DisplayName("CRUD et recherche")
    class Crud {

        @Test
        @DisplayName("deleteProjetDetaille supprime par identifiant")
        void delete_deletesById() {
            service.deleteProjetDetaille(1L);

            verify(projetDetailleRepository).deleteById(1L);
            verifyNoMoreInteractions(projetDetailleRepository, projetRepository);
        }

        @Test
        @DisplayName("getProjetDetailleById renvoie le détail trouvé, ou null si inconnu (contrat actuel)")
        void getById_foundOrNull() {
            when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(detail));
            when(projetDetailleRepository.findById(99L)).thenReturn(Optional.empty());

            assertThat(service.getProjetDetailleById(1L)).isSameAs(detail);
            assertThat(service.getProjetDetailleById(99L)).isNull();
        }

        @Test
        @DisplayName("getAllProjetsDetailles renvoie tous les détails")
        void getAll_returnsAll() {
            when(projetDetailleRepository.findAll()).thenReturn(List.of(detail));

            assertThat(service.getAllProjetsDetailles()).containsExactly(detail);
        }

        @Test
        @DisplayName("getProjetDetaillesByProjet délègue à findByProjetId")
        void getByProjet_delegatesToRepository() {
            when(projetDetailleRepository.findByProjetId(20L)).thenReturn(List.of(detail));

            assertThat(service.getProjetDetaillesByProjet(20L)).containsExactly(detail);
            verify(projetDetailleRepository).findByProjetId(20L);
        }
    }

    @Nested
    @DisplayName("Affectation à un projet")
    class AssignProjet {

        @Test
        @DisplayName("relie le détail au projet puis l'enregistre")
        void assignsAndSaves() {
            when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(detail));
            when(projetRepository.findById(20L)).thenReturn(Optional.of(projet));
            when(projetDetailleRepository.save(detail)).thenReturn(detail);

            assertThat(service.assignProjetDetailleToProjet(1L, 20L).getProjet()).isSameAs(projet);
            verify(projetDetailleRepository).save(detail);
        }

        @Test
        @DisplayName("D4e – projet inconnu : RessourceIntrouvableException, détail ni dissocié ni enregistré")
        void unknownProjet_throwsWithoutSaving() {
            detail.setProjet(projet);
            when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(detail));
            when(projetRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.assignProjetDetailleToProjet(1L, 99L))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Projet introuvable : id=99");

            assertThat(detail.getProjet()).isSameAs(projet); // lien d'origine conservé
            verify(projetDetailleRepository, never()).save(any());
        }

        @Test
        @DisplayName("D4f – détail inconnu : RessourceIntrouvableException, rien n'est enregistré")
        void unknownDetail_throwsWithoutSaving() {
            when(projetDetailleRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.assignProjetDetailleToProjet(99L, 20L))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("ProjetDetaille introuvable : id=99");

            verify(projetDetailleRepository, never()).save(any());
        }
    }
}
