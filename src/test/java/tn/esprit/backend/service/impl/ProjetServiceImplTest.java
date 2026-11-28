package tn.esprit.backend.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.dto.ProjetRequest;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.exception.RessourceIntrouvableException;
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
 * Tests unitaires du service Projet (repository simulé).
 */
@ExtendWith(MockitoExtension.class)
class ProjetServiceImplTest {

    @Mock
    ProjetRepository projetRepository;

    @InjectMocks
    ProjetServiceImpl service;

    private Projet projet;

    @BeforeEach
    void setUp() {
        projet = new Projet();
        projet.setId(1L);
        projet.setSujet("Pipeline CI/CD");
    }

    /** save() renvoie l'entité qu'on lui passe, comme le ferait JPA. */
    private void saveRenvoieSonArgument() {
        when(projetRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("addProjet crée une nouvelle entité avec le sujet, en ignorant un éventuel id")
    void addProjet_createsNewEntity() {
        saveRenvoieSonArgument();

        Projet cree = service.addProjet(new ProjetRequest(99L, "Pipeline CI/CD"));

        assertThat(cree.getId()).isNull(); // la création ne réutilise jamais un id reçu
        assertThat(cree.getSujet()).isEqualTo("Pipeline CI/CD");
        assertThat(cree.getEquipes()).isEmpty();
        assertThat(cree.getProjetsDetailles()).isEmpty();
        verify(projetRepository).save(cree);
        verifyNoMoreInteractions(projetRepository); // aucune recherche : pas d'écrasement du projet 99
    }

    @Test
    @DisplayName("updateProjet modifie le projet existant et conserve ses équipes et ses détails")
    void updateProjet_updatesExistingAndKeepsAssociations() {
        Equipe alpha = new Equipe();
        alpha.setId(5L);
        ProjetDetaille jenkins = new ProjetDetaille();
        jenkins.setId(7L);
        projet.getEquipes().add(alpha);
        projet.getProjetsDetailles().add(jenkins);
        when(projetRepository.findById(1L)).thenReturn(Optional.of(projet));
        saveRenvoieSonArgument();

        Projet modifie = service.updateProjet(new ProjetRequest(1L, "Supervision"));

        assertThat(modifie).isSameAs(projet); // c'est l'entité chargée qui est modifiée
        assertThat(modifie.getSujet()).isEqualTo("Supervision");
        assertThat(modifie.getEquipes()).containsExactly(alpha);
        assertThat(modifie.getProjetsDetailles()).containsExactly(jenkins);
    }

    @Test
    @DisplayName("updateProjet d'un projet inconnu : RessourceIntrouvableException, rien n'est enregistré")
    void updateProjet_unknown() {
        when(projetRepository.findById(99L)).thenReturn(Optional.empty());
        ProjetRequest r = new ProjetRequest(99L, "X");

        assertThatThrownBy(() -> service.updateProjet(r))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Projet introuvable : id=99");
        verify(projetRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateProjet sans id : RessourceIntrouvableException, aucun accès au repository")
    void updateProjet_withoutId() {
        ProjetRequest r = new ProjetRequest(null, "X");

        assertThatThrownBy(() -> service.updateProjet(r))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Projet introuvable : id=null");
        verifyNoMoreInteractions(projetRepository);
    }

    @Test
    @DisplayName("deleteProjet supprime par identifiant")
    void deleteProjet_deletesById() {
        service.deleteProjet(1L);

        verify(projetRepository).deleteById(1L);
        verifyNoMoreInteractions(projetRepository);
    }

    @Test
    @DisplayName("getProjetById renvoie le projet trouvé")
    void getProjetById_found() {
        when(projetRepository.findById(1L)).thenReturn(Optional.of(projet));

        assertThat(service.getProjetById(1L)).isSameAs(projet);
    }

    @Test
    @DisplayName("getProjetById renvoie null si l'identifiant est inconnu (contrat actuel)")
    void getProjetById_notFound_returnsNull() {
        when(projetRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(service.getProjetById(99L)).isNull();
    }

    @Test
    @DisplayName("getAllProjets renvoie tous les projets du repository")
    void getAllProjets_returnsAll() {
        Projet autre = new Projet();
        autre.setId(2L);
        when(projetRepository.findAll()).thenReturn(List.of(projet, autre));

        assertThat(service.getAllProjets()).containsExactly(projet, autre);
    }
}
