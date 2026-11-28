package tn.esprit.backend.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.dto.EntrepriseRequest;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.exception.RessourceIntrouvableException;
import tn.esprit.backend.repository.EntrepriseRepository;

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

    /** save() renvoie l'entité qu'on lui passe, comme le ferait JPA. */
    private void saveRenvoieSonArgument() {
        when(entrepriseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("addEntreprise crée une nouvelle entité avec nom et adresse, en ignorant un éventuel id")
    void addEntreprise_createsNewEntity() {
        saveRenvoieSonArgument();

        Entreprise creee = service.addEntreprise(new EntrepriseRequest(99L, "Esprit", "Tunis"));

        assertThat(creee.getId()).isNull(); // la création ne réutilise jamais un id reçu
        assertThat(creee.getNom()).isEqualTo("Esprit");
        assertThat(creee.getAdresse()).isEqualTo("Tunis");
        assertThat(creee.getEquipes()).isEmpty();
        verify(entrepriseRepository).save(creee);
        verifyNoMoreInteractions(entrepriseRepository); // aucune recherche : pas d'écrasement de l'entité 99
    }

    @Test
    @DisplayName("updateEntreprise modifie l'entité existante et conserve ses équipes")
    void updateEntreprise_updatesExistingAndKeepsEquipes() {
        Equipe alpha = new Equipe();
        alpha.setId(5L);
        entreprise.getEquipes().add(alpha);
        when(entrepriseRepository.findById(1L)).thenReturn(Optional.of(entreprise));
        saveRenvoieSonArgument();

        Entreprise modifiee = service.updateEntreprise(new EntrepriseRequest(1L, "Esprit Ghazala", "Ariana"));

        assertThat(modifiee).isSameAs(entreprise); // c'est l'entité chargée qui est modifiée
        assertThat(modifiee.getNom()).isEqualTo("Esprit Ghazala");
        assertThat(modifiee.getAdresse()).isEqualTo("Ariana");
        assertThat(modifiee.getEquipes()).containsExactly(alpha);
    }

    @Test
    @DisplayName("updateEntreprise d'une entreprise inconnue : RessourceIntrouvableException, rien n'est enregistré")
    void updateEntreprise_unknown() {
        when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());
        EntrepriseRequest r = new EntrepriseRequest(99L, "X", "Y");

        assertThatThrownBy(() -> service.updateEntreprise(r))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Entreprise introuvable : id=99");
        verify(entrepriseRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateEntreprise sans id : RessourceIntrouvableException, aucun accès au repository")
    void updateEntreprise_withoutId() {
        EntrepriseRequest r = new EntrepriseRequest(null, "X", "Y");

        assertThatThrownBy(() -> service.updateEntreprise(r))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Entreprise introuvable : id=null");
        verifyNoMoreInteractions(entrepriseRepository);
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
