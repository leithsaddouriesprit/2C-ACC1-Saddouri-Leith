package tn.esprit.backend.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests JPA sur H2 : requête dérivée findByProjetId et persistance
 * de l'association ProjetDetaille → Projet (ManyToOne).
 */
@DataJpaTest
class ProjetDetailleRepositoryTest {

    @Autowired
    TestEntityManager em;

    @Autowired
    ProjetDetailleRepository projetDetailleRepository;

    private Projet projet(String sujet) {
        Projet p = new Projet();
        p.setSujet(sujet);
        return em.persist(p);
    }

    private ProjetDetaille detail(String technologie, Projet projet) {
        ProjetDetaille d = new ProjetDetaille();
        d.setDescription("Détail " + technologie);
        d.setTechnologie(technologie);
        d.setCoutProvisoire(1500.5);
        d.setDateDebut(LocalDate.of(2026, 1, 15));
        d.setProjet(projet);
        return em.persist(d);
    }

    @Test
    @DisplayName("findByProjetId ne renvoie que les détails du projet demandé")
    void findByProjetId_filtersByProjet() {
        Projet ci = projet("CI/CD");
        Projet autre = projet("Autre");
        detail("Jenkins", ci);
        detail("SonarQube", ci);
        detail("Grafana", autre);
        detail("Sans projet", null);
        em.flush();
        em.clear();

        assertThat(projetDetailleRepository.findByProjetId(ci.getId()))
                .extracting(ProjetDetaille::getTechnologie)
                .containsExactlyInAnyOrder("Jenkins", "SonarQube");
    }

    @Test
    @DisplayName("findByProjetId renvoie une liste vide pour un projet inconnu")
    void findByProjetId_unknown() {
        detail("Jenkins", projet("CI/CD"));
        em.flush();

        assertThat(projetDetailleRepository.findByProjetId(999L)).isEmpty();
    }

    @Test
    @DisplayName("Le projet, la date et le coût d'un détail sont relus depuis la base")
    void fieldsAndProjet_arePersisted() {
        Projet ci = projet("CI/CD");
        Long id = detail("Jenkins", ci).getId();
        em.flush();
        em.clear();

        ProjetDetaille relu = projetDetailleRepository.findById(id).orElseThrow();
        assertThat(relu.getProjet().getId()).isEqualTo(ci.getId());
        assertThat(relu.getDateDebut()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(relu.getCoutProvisoire()).isEqualTo(1500.5);

        // Côté inverse (mappedBy = "projet") : le projet retrouve ses détails.
        assertThat(em.find(Projet.class, ci.getId()).getProjetsDetailles())
                .extracting(ProjetDetaille::getTechnologie)
                .containsExactly("Jenkins");
    }
}
