package tn.esprit.backend.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests JPA sur H2 : requête dérivée findByEntrepriseId et persistance
 * des associations Equipe → Entreprise (ManyToOne) et Equipe ↔ Projet (ManyToMany).
 */
@DataJpaTest
class EquipeRepositoryTest {

    @Autowired
    TestEntityManager em;

    @Autowired
    EquipeRepository equipeRepository;

    private Entreprise entreprise(String nom) {
        Entreprise e = new Entreprise();
        e.setNom(nom);
        e.setAdresse("Tunis");
        return em.persist(e);
    }

    private Equipe equipe(String nom, Entreprise entreprise) {
        Equipe e = new Equipe();
        e.setNom(nom);
        e.setSpecialite("DevOps");
        e.setEntreprise(entreprise);
        return em.persist(e);
    }

    private Projet projet(String sujet) {
        Projet p = new Projet();
        p.setSujet(sujet);
        return em.persist(p);
    }

    @Test
    @DisplayName("findByEntrepriseId ne renvoie que les équipes de l'entreprise demandée")
    void findByEntrepriseId_filtersByEntreprise() {
        Entreprise esprit = entreprise("Esprit");
        Entreprise autre = entreprise("Autre");
        equipe("Alpha", esprit);
        equipe("Beta", esprit);
        equipe("Gamma", autre);
        equipe("Sans entreprise", null);
        em.flush();
        em.clear();

        assertThat(equipeRepository.findByEntrepriseId(esprit.getId()))
                .extracting(Equipe::getNom)
                .containsExactlyInAnyOrder("Alpha", "Beta");
    }

    @Test
    @DisplayName("findByEntrepriseId renvoie une liste vide pour une entreprise inconnue")
    void findByEntrepriseId_unknown() {
        equipe("Alpha", entreprise("Esprit"));
        em.flush();

        assertThat(equipeRepository.findByEntrepriseId(999L)).isEmpty();
    }

    @Test
    @DisplayName("L'entreprise d'une équipe est relue depuis la base (ManyToOne)")
    void manyToOne_entreprise_isPersisted() {
        Entreprise esprit = entreprise("Esprit");
        Long id = equipe("Alpha", esprit).getId();
        em.flush();
        em.clear();

        Equipe relue = equipeRepository.findById(id).orElseThrow();
        assertThat(relue.getEntreprise().getId()).isEqualTo(esprit.getId());
        assertThat(relue.getEntreprise().getNom()).isEqualTo("Esprit");
    }

    @Test
    @DisplayName("Les projets d'une équipe sont persistés et visibles des deux côtés (ManyToMany)")
    void manyToMany_projets_isPersistedOnBothSides() {
        Projet ci = projet("CI/CD");
        Projet supervision = projet("Supervision");
        Equipe alpha = equipe("Alpha", null);
        alpha.getProjets().add(ci);
        alpha.getProjets().add(supervision);
        em.flush();
        em.clear();

        Equipe relue = equipeRepository.findById(alpha.getId()).orElseThrow();
        assertThat(relue.getProjets()).extracting(Projet::getSujet)
                .containsExactlyInAnyOrder("CI/CD", "Supervision");

        // Côté inverse (mappedBy = "projets") : le projet retrouve l'équipe.
        Projet ciRelu = em.find(Projet.class, ci.getId());
        assertThat(ciRelu.getEquipes()).extracting(Equipe::getNom).containsExactly("Alpha");
    }

    @Test
    @DisplayName("Seul le côté propriétaire (Equipe.projets) enregistre l'association")
    void manyToMany_inverseSideAloneIsNotPersisted() {
        Projet ci = projet("CI/CD");
        Equipe alpha = equipe("Alpha", null);
        // Ajout uniquement côté inverse : JPA l'ignore à l'écriture.
        ci.getEquipes().add(alpha);
        em.flush();
        em.clear();

        assertThat(equipeRepository.findById(alpha.getId()).orElseThrow().getProjets()).isEmpty();
    }
}
