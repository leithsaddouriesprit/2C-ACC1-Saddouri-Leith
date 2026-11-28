package tn.esprit.backend.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import tn.esprit.backend.dto.EntrepriseRef;
import tn.esprit.backend.dto.EquipeRequest;
import tn.esprit.backend.dto.ProjetDetailleRequest;
import tn.esprit.backend.dto.ProjetRef;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.exception.RessourceIntrouvableException;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests d'intégration service + JPA (H2) : on rejoue exactement ce que fait l'API
 * lors d'une mise à jour, c'est-à-dire un objet reconstruit depuis le JSON,
 * détaché de la base, et transmis tel quel au service.
 */
@DataJpaTest
@Import({EquipeServiceImpl.class, ProjetDetailleServiceImpl.class})
class MiseAJourAssociationsIntegrationTest {

    @Autowired
    TestEntityManager em;

    @Autowired
    EquipeServiceImpl equipeService;

    @Autowired
    ProjetDetailleServiceImpl projetDetailleService;

    @Test
    @DisplayName("assignEquipeToProjet enregistre réellement l'association en base")
    void assignEquipeToProjet_persistsJoinRow() {
        Equipe alpha = new Equipe();
        alpha.setNom("Alpha");
        em.persist(alpha);
        Projet ci = new Projet();
        ci.setSujet("CI/CD");
        em.persist(ci);
        em.flush();
        em.clear();

        equipeService.assignEquipeToProjet(alpha.getId(), ci.getId());
        em.flush();
        em.clear();

        assertThat(em.find(Equipe.class, alpha.getId()).getProjets())
                .extracting(Projet::getId).containsExactly(ci.getId());
    }

    @Test
    @DisplayName("assignProjetDetailleToProjet enregistre réellement le lien en base")
    void assignProjetDetailleToProjet_persistsLink() {
        Projet ci = new Projet();
        ci.setSujet("CI/CD");
        em.persist(ci);
        ProjetDetaille detail = new ProjetDetaille();
        detail.setTechnologie("Jenkins");
        em.persist(detail);
        em.flush();
        em.clear();

        projetDetailleService.assignProjetDetailleToProjet(detail.getId(), ci.getId());
        em.flush();
        em.clear();

        assertThat(em.find(ProjetDetaille.class, detail.getId()).getProjet().getId()).isEqualTo(ci.getId());
    }

    @Test
    @DisplayName("D4 – affectation à une entreprise inconnue : l'équipe garde son entreprise en base")
    void assignEquipeToUnknownEntreprise_keepsLinkInDatabase() {
        Entreprise esprit = new Entreprise();
        esprit.setNom("Esprit");
        em.persist(esprit);
        Equipe alpha = new Equipe();
        alpha.setNom("Alpha");
        alpha.setEntreprise(esprit);
        em.persist(alpha);
        em.flush();
        em.clear();
        Long equipeId = alpha.getId();

        assertThatThrownBy(() -> equipeService.assignEquipeToEntreprise(equipeId, 999L))
                .isInstanceOf(RessourceIntrouvableException.class);
        em.flush();
        em.clear();

        assertThat(em.find(Equipe.class, equipeId).getEntreprise().getId()).isEqualTo(esprit.getId());
    }

    @Test
    @DisplayName("D4 – affectation à un projet inconnu : le détail garde son projet en base")
    void assignDetailToUnknownProjet_keepsLinkInDatabase() {
        Projet ci = new Projet();
        ci.setSujet("CI/CD");
        em.persist(ci);
        ProjetDetaille detail = new ProjetDetaille();
        detail.setTechnologie("Jenkins");
        detail.setProjet(ci);
        em.persist(detail);
        em.flush();
        em.clear();
        Long detailId = detail.getId();

        assertThatThrownBy(() -> projetDetailleService.assignProjetDetailleToProjet(detailId, 999L))
                .isInstanceOf(RessourceIntrouvableException.class);
        em.flush();
        em.clear();

        assertThat(em.find(ProjetDetaille.class, detailId).getProjet().getId()).isEqualTo(ci.getId());
    }

    // --- Equipe (D2 et contrat d'association) : requêtes construites comme Jackson le ferait -----

    private Entreprise entreprisePersistee(String nom) {
        Entreprise e = new Entreprise();
        e.setNom(nom);
        return em.persist(e);
    }

    /** Équipe en base, rattachée à une entreprise et affectée à un projet. */
    private Equipe equipePersistee(Entreprise entreprise, Projet projet) {
        Equipe e = new Equipe();
        e.setNom("Alpha");
        e.setSpecialite("DevOps");
        e.setEntreprise(entreprise);
        e.getProjets().add(projet);
        em.persist(e);
        em.flush();
        em.clear();
        return e;
    }

    /** Requête sans clé "entreprise". */
    private static EquipeRequest requeteEquipe(Long id) {
        EquipeRequest r = new EquipeRequest();
        r.setId(id);
        r.setNom("Alpha 2");
        r.setSpecialite("SRE");
        return r;
    }

    private Equipe relireEquipe(Long id) {
        em.flush();
        em.clear();
        return em.find(Equipe.class, id);
    }

    @Test
    @DisplayName("Création avec entreprise {id} : le lien est enregistré et retrouvé par findByEntrepriseId")
    void addEquipe_withEntreprise_persistsLink() {
        Entreprise esprit = entreprisePersistee("Esprit");
        EquipeRequest r = requeteEquipe(null);
        r.setEntreprise(new EntrepriseRef(esprit.getId()));

        Long id = equipeService.addEquipe(r).getId();

        assertThat(relireEquipe(id).getEntreprise().getId()).isEqualTo(esprit.getId());
        assertThat(equipeService.getEquipesByEntreprise(esprit.getId()))
                .extracting(Equipe::getId).containsExactly(id);
    }

    @Test
    @DisplayName("Création avec une entreprise inconnue : 404 métier, aucune équipe créée")
    void addEquipe_unknownEntreprise_createsNothing() {
        int avant = equipeService.getAllEquipes().size();
        EquipeRequest r = requeteEquipe(null);
        r.setEntreprise(new EntrepriseRef(999L));

        assertThatThrownBy(() -> equipeService.addEquipe(r))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Entreprise introuvable : id=999");
        em.flush();
        em.clear();

        assertThat(equipeService.getAllEquipes()).hasSize(avant);
    }

    @Test
    @DisplayName("D2 – modification sans clé entreprise : entreprise et projets conservés en base")
    void updateEquipe_entrepriseAbsente_keepsEntrepriseAndProjets() {
        Entreprise esprit = entreprisePersistee("Esprit");
        Projet ci = projetPersiste("CI/CD");
        Equipe alpha = equipePersistee(esprit, ci);

        equipeService.updateEquipe(requeteEquipe(alpha.getId()));

        Equipe relue = relireEquipe(alpha.getId());
        assertThat(relue.getNom()).isEqualTo("Alpha 2");
        assertThat(relue.getSpecialite()).isEqualTo("SRE");
        assertThat(relue.getEntreprise().getId()).isEqualTo(esprit.getId());
        assertThat(relue.getProjets())
                .as("projets de l'équipe après mise à jour")
                .extracting(Projet::getId).containsExactly(ci.getId());
    }

    @Test
    @DisplayName("Modification avec \"entreprise\": null : dissociation en base, projets conservés")
    void updateEquipe_entrepriseNull_dissociates() {
        Projet ci = projetPersiste("CI/CD");
        Equipe alpha = equipePersistee(entreprisePersistee("Esprit"), ci);
        EquipeRequest r = requeteEquipe(alpha.getId());
        r.setEntreprise(null);

        equipeService.updateEquipe(r);

        Equipe relue = relireEquipe(alpha.getId());
        assertThat(relue.getEntreprise()).isNull();
        assertThat(relue.getProjets()).extracting(Projet::getId).containsExactly(ci.getId());
    }

    @Test
    @DisplayName("Modification avec une autre entreprise {id} : changement en base, projets conservés")
    void updateEquipe_autreEntreprise_changesEntreprise() {
        Projet ci = projetPersiste("CI/CD");
        Equipe alpha = equipePersistee(entreprisePersistee("Esprit"), ci);
        Entreprise sofrecom = entreprisePersistee("Sofrecom");
        EquipeRequest r = requeteEquipe(alpha.getId());
        r.setEntreprise(new EntrepriseRef(sofrecom.getId()));

        equipeService.updateEquipe(r);

        Equipe relue = relireEquipe(alpha.getId());
        assertThat(relue.getEntreprise().getId()).isEqualTo(sofrecom.getId());
        assertThat(relue.getProjets()).extracting(Projet::getId).containsExactly(ci.getId());
    }

    @Test
    @DisplayName("Modification avec une entreprise inconnue : 404 métier, équipe inchangée en base")
    void updateEquipe_unknownEntreprise_changesNothingInDatabase() {
        Entreprise esprit = entreprisePersistee("Esprit");
        Projet ci = projetPersiste("CI/CD");
        Equipe alpha = equipePersistee(esprit, ci);
        EquipeRequest r = requeteEquipe(alpha.getId());
        r.setEntreprise(new EntrepriseRef(999L));

        assertThatThrownBy(() -> equipeService.updateEquipe(r))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Entreprise introuvable : id=999");

        Equipe relue = relireEquipe(alpha.getId());
        assertThat(relue.getNom()).isEqualTo("Alpha");
        assertThat(relue.getSpecialite()).isEqualTo("DevOps");
        assertThat(relue.getEntreprise().getId()).isEqualTo(esprit.getId());
        assertThat(relue.getProjets()).extracting(Projet::getId).containsExactly(ci.getId());
    }

    // --- ProjetDetaille (D1, D3) : requêtes construites comme Jackson le ferait -------------

    private Projet projetPersiste(String sujet) {
        Projet p = new Projet();
        p.setSujet(sujet);
        return em.persist(p);
    }

    private ProjetDetaille detailPersiste(Projet projet) {
        ProjetDetaille d = new ProjetDetaille();
        d.setDescription("Jenkins");
        d.setTechnologie("Jenkins");
        d.setCoutProvisoire(1000.0);
        d.setDateDebut(LocalDate.of(2026, 1, 15));
        d.setProjet(projet);
        em.persist(d);
        em.flush();
        em.clear();
        return d;
    }

    private static ProjetDetailleRequest requete(Long id, double cout) {
        ProjetDetailleRequest r = new ProjetDetailleRequest();
        r.setId(id);
        r.setDescription("Jenkins");
        r.setTechnologie("Jenkins");
        r.setCoutProvisoire(cout);
        r.setDateDebut(LocalDate.of(2026, 1, 15));
        return r;
    }

    private ProjetDetaille relire(Long id) {
        em.flush();
        em.clear();
        return em.find(ProjetDetaille.class, id);
    }

    @Test
    @DisplayName("D1 – créer avec projet {id} enregistre le lien, retrouvé par findByProjetId")
    void addProjetDetaille_withProjet_persistsLink() {
        Projet ci = projetPersiste("CI/CD");
        ProjetDetailleRequest r = requete(null, 1500.0);
        r.setProjet(new ProjetRef(ci.getId()));

        Long id = projetDetailleService.addProjetDetaille(r).getId();

        assertThat(relire(id).getProjet().getId()).isEqualTo(ci.getId());
        assertThat(projetDetailleService.getProjetDetaillesByProjet(ci.getId()))
                .extracting(ProjetDetaille::getId).containsExactly(id);
    }

    @Test
    @DisplayName("D3 – modifier sans fournir \"projet\" conserve le projet en base")
    void updateProjetDetaille_projetAbsent_keepsProjet() {
        Projet ci = projetPersiste("CI/CD");
        ProjetDetaille detail = detailPersiste(ci);

        projetDetailleService.updateProjetDetaille(requete(detail.getId(), 2000.0));

        ProjetDetaille relu = relire(detail.getId());
        assertThat(relu.getCoutProvisoire()).isEqualTo(2000.0);
        assertThat(relu.getProjet().getId()).isEqualTo(ci.getId());
    }

    @Test
    @DisplayName("D3 – modifier avec \"projet\": null dissocie le détail en base")
    void updateProjetDetaille_projetNull_dissociates() {
        ProjetDetaille detail = detailPersiste(projetPersiste("CI/CD"));
        ProjetDetailleRequest r = requete(detail.getId(), 1000.0);
        r.setProjet(null);

        projetDetailleService.updateProjetDetaille(r);

        assertThat(relire(detail.getId()).getProjet()).isNull();
    }

    @Test
    @DisplayName("D3 – modifier avec un projet inconnu : 404 métier, détail inchangé en base")
    void updateProjetDetaille_unknownProjet_changesNothingInDatabase() {
        Projet ci = projetPersiste("CI/CD");
        ProjetDetaille detail = detailPersiste(ci);
        ProjetDetailleRequest r = requete(detail.getId(), 9999.0);
        r.setProjet(new ProjetRef(999L));

        assertThatThrownBy(() -> projetDetailleService.updateProjetDetaille(r))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Projet introuvable : id=999");

        ProjetDetaille relu = relire(detail.getId());
        assertThat(relu.getCoutProvisoire()).isEqualTo(1000.0);
        assertThat(relu.getProjet().getId()).isEqualTo(ci.getId());
    }
}
