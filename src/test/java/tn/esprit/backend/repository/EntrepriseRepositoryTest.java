package tn.esprit.backend.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;

import java.sql.SQLIntegrityConstraintViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests JPA sur H2 : côté inverse Entreprise.equipes (OneToMany mappedBy)
 * et intégrité référentielle à la suppression.
 */
@DataJpaTest
class EntrepriseRepositoryTest {

    @Autowired
    TestEntityManager em;

    @Autowired
    EntrepriseRepository entrepriseRepository;

    private Entreprise persistEntrepriseAvecEquipe() {
        Entreprise esprit = new Entreprise();
        esprit.setNom("Esprit");
        esprit.setAdresse("Tunis");
        em.persist(esprit);

        Equipe alpha = new Equipe();
        alpha.setNom("Alpha");
        alpha.setSpecialite("DevOps");
        alpha.setEntreprise(esprit);
        em.persist(alpha);
        em.flush();
        em.clear();
        return esprit;
    }

    @Test
    @DisplayName("Une entreprise relue retrouve ses équipes (OneToMany, chargement paresseux)")
    void equipes_areLoadedFromInverseSide() {
        Long id = persistEntrepriseAvecEquipe().getId();

        Entreprise relue = entrepriseRepository.findById(id).orElseThrow();
        assertThat(relue.getEquipes()).extracting(Equipe::getNom).containsExactly("Alpha");
    }

    @Test
    @DisplayName("Supprimer une entreprise encore référencée par une équipe est refusé par la base")
    void delete_referencedEntreprise_isRejected() {
        Long id = persistEntrepriseAvecEquipe().getId();

        // Dans la transaction du test, deleteById ne fait que planifier la suppression : aucun SQL n'est envoyé.
        assertThatCode(() -> entrepriseRepository.deleteById(id)).doesNotThrowAnyException();

        // Le DELETE part au flush : c'est là que la base refuse, à cause de la clé étrangère equipes → entreprises.
        // Comportement actuel : l'API renverra donc une erreur 500 générique (point à traiter avec les erreurs explicites).
        assertThatThrownBy(entrepriseRepository::flush)
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasRootCauseInstanceOf(SQLIntegrityConstraintViolationException.class);
    }

    @Test
    @DisplayName("Supprimer une entreprise sans équipe fonctionne")
    void delete_unreferencedEntreprise() {
        Entreprise seule = new Entreprise();
        seule.setNom("Seule");
        Long id = em.persistAndFlush(seule).getId();

        entrepriseRepository.deleteById(id);
        entrepriseRepository.flush();

        assertThat(entrepriseRepository.findById(id)).isEmpty();
    }
}
