package tn.esprit.backend.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.repository.ProjetRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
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

    @Test
    @DisplayName("addProjet enregistre le projet et renvoie l'entité sauvegardée")
    void addProjet_savesAndReturnsEntity() {
        when(projetRepository.save(projet)).thenReturn(projet);

        assertThat(service.addProjet(projet)).isSameAs(projet);
        verify(projetRepository).save(projet);
        verifyNoMoreInteractions(projetRepository);
    }

    @Test
    @DisplayName("updateProjet enregistre le projet modifié")
    void updateProjet_savesAndReturnsEntity() {
        projet.setSujet("Supervision");
        when(projetRepository.save(projet)).thenReturn(projet);

        assertThat(service.updateProjet(projet).getSujet()).isEqualTo("Supervision");
        verify(projetRepository).save(projet);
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
