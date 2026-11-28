package tn.esprit.backend.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.repository.EntrepriseRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires du service Entreprise.
 * Le repository est simulé (Mockito) : aucune base de données n'est utilisée.
 */
@ExtendWith(MockitoExtension.class)
class EntrepriseServiceImplTest {

    @Mock
    EntrepriseRepository entrepriseRepository;

    @InjectMocks
    EntrepriseServiceImpl service;

    private Entreprise entreprise;

    @BeforeEach
    void setUp() {
        entreprise = new Entreprise();
        entreprise.setId(1L);
        entreprise.setNom("Esprit");
        entreprise.setAdresse("Tunis");
    }

    @Test
    @DisplayName("addEntreprise enregistre l'entreprise et renvoie l'entité sauvegardée")
    void addEntreprise_savesAndReturnsEntity() {
        when(entrepriseRepository.save(entreprise)).thenReturn(entreprise);

        Entreprise result = service.addEntreprise(entreprise);

        assertThat(result).isSameAs(entreprise);
        verify(entrepriseRepository).save(entreprise);
        verifyNoMoreInteractions(entrepriseRepository);
    }

    @Test
    @DisplayName("updateEntreprise enregistre l'entreprise modifiée")
    void updateEntreprise_savesAndReturnsEntity() {
        entreprise.setNom("Esprit Ghazala");
        when(entrepriseRepository.save(entreprise)).thenReturn(entreprise);

        Entreprise result = service.updateEntreprise(entreprise);

        assertThat(result.getNom()).isEqualTo("Esprit Ghazala");
        verify(entrepriseRepository).save(entreprise);
    }

    @Test
    @DisplayName("deleteEntreprise supprime par identifiant")
    void deleteEntreprise_deletesById() {
        service.deleteEntreprise(1L);

        verify(entrepriseRepository).deleteById(1L);
        verifyNoMoreInteractions(entrepriseRepository);
    }

    @Test
    @DisplayName("getEntrepriseById renvoie l'entreprise trouvée")
    void getEntrepriseById_found() {
        when(entrepriseRepository.findById(1L)).thenReturn(Optional.of(entreprise));

        assertThat(service.getEntrepriseById(1L)).isSameAs(entreprise);
    }

    @Test
    @DisplayName("getEntrepriseById renvoie null si l'identifiant est inconnu (contrat actuel)")
    void getEntrepriseById_notFound_returnsNull() {
        when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(service.getEntrepriseById(99L)).isNull();
    }

    @Test
    @DisplayName("getAllEntreprises renvoie toutes les entreprises du repository")
    void getAllEntreprises_returnsAll() {
        Entreprise autre = new Entreprise();
        autre.setId(2L);
        when(entrepriseRepository.findAll()).thenReturn(List.of(entreprise, autre));

        assertThat(service.getAllEntreprises()).containsExactly(entreprise, autre);
    }

    @Test
    @DisplayName("getAllEntreprises renvoie une liste vide s'il n'y a aucune entreprise")
    void getAllEntreprises_empty() {
        when(entrepriseRepository.findAll()).thenReturn(List.of());

        assertThat(service.getAllEntreprises()).isEmpty();
    }
}
