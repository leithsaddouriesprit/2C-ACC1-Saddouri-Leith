package tn.esprit.backend.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comportement utile des entités : les collections sont initialisées par le
 * constructeur sans argument, celui qu'utilisent JPA et Jackson. Le service
 * EquipeServiceImpl.assignEquipeToProjet s'appuie dessus (getProjets().add(...)).
 * Les getters/setters générés par Lombok ne sont pas testés un par un.
 */
class EntitesTest {

    @Test
    @DisplayName("Entreprise : la liste des équipes est vide et modifiable")
    void entreprise_equipes() {
        Entreprise e = new Entreprise();
        assertThat(e.getEquipes()).isEmpty();
        e.getEquipes().add(new Equipe());
        assertThat(e.getEquipes()).hasSize(1);
    }

    @Test
    @DisplayName("Equipe : la liste des projets est vide et modifiable")
    void equipe_projets() {
        Equipe e = new Equipe();
        assertThat(e.getProjets()).isEmpty();
        e.getProjets().add(new Projet());
        assertThat(e.getProjets()).hasSize(1);
    }

    @Test
    @DisplayName("Projet : les listes d'équipes et de détails sont vides et modifiables")
    void projet_collections() {
        Projet p = new Projet();
        assertThat(p.getEquipes()).isEmpty();
        assertThat(p.getProjetsDetailles()).isEmpty();
        p.getProjetsDetailles().add(new ProjetDetaille());
        assertThat(p.getProjetsDetailles()).hasSize(1);
    }
}
