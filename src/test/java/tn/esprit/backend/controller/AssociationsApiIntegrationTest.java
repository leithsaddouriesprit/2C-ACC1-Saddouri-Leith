package tn.esprit.backend.controller;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.repository.EquipeRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de bout en bout sur H2 : vrai JSON → Jackson → contrôleur → service → JPA, puis relecture.
 * Chaque test est annulé à la fin (@Transactional) ; flush/clear force une vraie relecture en base.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AssociationsApiIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    EntityManager em;

    @Autowired
    EquipeRepository equipeRepository;

    /** Exécute la requête, vérifie 200 et renvoie l'"id" du JSON de réponse. */
    private long idDe(MockHttpServletRequestBuilder requete) throws Exception {
        String json = mockMvc.perform(requete).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requete, String corps) {
        return requete.contentType(MediaType.APPLICATION_JSON).content(corps);
    }

    private long creerProjet(String sujet) throws Exception {
        return idDe(json(post("/projet/add"), "{\"sujet\":\"" + sujet + "\"}"));
    }

    private void viderCache() {
        em.flush();
        em.clear();
    }

    @Test
    @DisplayName("ProjetDetaille : création avec projet, relecture, conservation, dissociation et projet inconnu")
    void projetDetaille_cycleComplet() throws Exception {
        long projetId = creerProjet("Pipeline CI/CD");

        // 1. Création d'un détail qui référence le projet par son identifiant
        long detailId = idDe(json(post("/projet-detaille/add"), """
                {"description":"Jenkins","technologie":"Jenkins","coutProvisoire":1500.5,
                 "dateDebut":"2026-01-15","projet":{"id":%d}}""".formatted(projetId)));
        viderCache();

        // 2. Relecture : projet {id, sujet}, sans collections imbriquées
        mockMvc.perform(get("/projet-detaille/get/" + detailId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projet.id").value(projetId))
                .andExpect(jsonPath("$.projet.sujet").value("Pipeline CI/CD"))
                .andExpect(jsonPath("$.projet.projetsDetailles").doesNotExist());
        mockMvc.perform(get("/projet-detaille/by-projet/" + projetId))
                .andExpect(jsonPath("$[0].id").value(detailId));

        // 3. Modification sans clé "projet" : le lien est conservé
        mockMvc.perform(json(put("/projet-detaille/update"), """
                        {"id":%d,"description":"Jenkins","technologie":"Jenkins",
                         "coutProvisoire":2000,"dateDebut":"2026-01-15"}""".formatted(detailId)))
                .andExpect(status().isOk());
        viderCache();
        mockMvc.perform(get("/projet-detaille/get/" + detailId))
                .andExpect(jsonPath("$.coutProvisoire").value(2000.0))
                .andExpect(jsonPath("$.projet.id").value(projetId));

        // 4. Projet inconnu : 404 et rien ne change
        mockMvc.perform(json(put("/projet-detaille/update"), """
                        {"id":%d,"description":"Modifié","technologie":"X",
                         "coutProvisoire":1,"dateDebut":"2026-01-15","projet":{"id":999999}}""".formatted(detailId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Projet introuvable : id=999999"));
        viderCache();
        mockMvc.perform(get("/projet-detaille/get/" + detailId))
                .andExpect(jsonPath("$.description").value("Jenkins"))
                .andExpect(jsonPath("$.projet.id").value(projetId));

        // 5. "projet": null explicite : dissociation
        mockMvc.perform(json(put("/projet-detaille/update"), """
                        {"id":%d,"description":"Jenkins","technologie":"Jenkins",
                         "coutProvisoire":2000,"dateDebut":"2026-01-15","projet":null}""".formatted(detailId)))
                .andExpect(status().isOk());
        viderCache();
        mockMvc.perform(get("/projet-detaille/get/" + detailId))
                .andExpect(jsonPath("$.projet").value(nullValue()));
    }

    @Test
    @DisplayName("ProjetDetaille : créer avec un projet inconnu répond 404 et ne crée rien")
    void projetDetaille_creationAvecProjetInconnu() throws Exception {
        String avant = mockMvc.perform(get("/projet-detaille/all")).andReturn().getResponse().getContentAsString();

        mockMvc.perform(json(post("/projet-detaille/add"), """
                        {"description":"x","technologie":"y","coutProvisoire":1,
                         "dateDebut":"2026-01-15","projet":{"id":999999}}"""))
                .andExpect(status().isNotFound());
        viderCache();

        String apres = mockMvc.perform(get("/projet-detaille/all")).andReturn().getResponse().getContentAsString();
        assertThat(apres).isEqualTo(avant);
    }

    private long creerEntreprise(String nom) throws Exception {
        return idDe(json(post("/entreprise/add"), "{\"nom\":\"" + nom + "\",\"adresse\":\"Tunis\"}"));
    }

    private Equipe relireEquipe(long id) {
        viderCache();
        return equipeRepository.findById(id).orElseThrow();
    }

    @Test
    @DisplayName("Equipe : création, conservation, entreprise inconnue, dissociation et changement d'entreprise")
    void equipe_cycleComplet() throws Exception {
        long esprit = creerEntreprise("Esprit");
        long sofrecom = creerEntreprise("Sofrecom");
        long projetId = creerProjet("Supervision");

        // 1. Création avec "entreprise": {id}, puis affectation d'un projet (requêtes séparées)
        long equipeId = idDe(json(post("/equipe/add"),
                "{\"nom\":\"Alpha\",\"specialite\":\"DevOps\",\"entreprise\":{\"id\":" + esprit + "}}"));
        viderCache();
        mockMvc.perform(put("/equipe/assign-projet/" + equipeId + "/" + projetId)).andExpect(status().isOk());
        viderCache();

        // Format de réponse inchangé : entreprise complète, pas de projets publiés
        mockMvc.perform(get("/equipe/get/" + equipeId))
                .andExpect(jsonPath("$.entreprise.id").value(esprit))
                .andExpect(jsonPath("$.entreprise.nom").value("Esprit"))
                .andExpect(jsonPath("$.entreprise.adresse").value("Tunis"))
                .andExpect(jsonPath("$.projets").doesNotExist());

        // 2. Modification sans clé "entreprise" : entreprise et projets conservés
        mockMvc.perform(json(put("/equipe/update"),
                        "{\"id\":" + equipeId + ",\"nom\":\"Alpha 2\",\"specialite\":\"SRE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Alpha 2"))
                .andExpect(jsonPath("$.entreprise.id").value(esprit));
        Equipe relue = relireEquipe(equipeId);
        assertThat(relue.getSpecialite()).isEqualTo("SRE");
        assertThat(relue.getEntreprise().getId()).isEqualTo(esprit);
        assertThat(relue.getProjets()).extracting(Projet::getId).containsExactly(projetId);

        // 3. Entreprise inconnue : 404 et rien ne change
        mockMvc.perform(json(put("/equipe/update"),
                        "{\"id\":" + equipeId + ",\"nom\":\"Modifié\",\"specialite\":\"X\",\"entreprise\":{\"id\":999999}}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Entreprise introuvable : id=999999"));
        relue = relireEquipe(equipeId);
        assertThat(relue.getNom()).isEqualTo("Alpha 2");
        assertThat(relue.getEntreprise().getId()).isEqualTo(esprit);

        // 4. "entreprise": null : dissociation explicite, projets conservés
        mockMvc.perform(json(put("/equipe/update"),
                        "{\"id\":" + equipeId + ",\"nom\":\"Alpha 2\",\"specialite\":\"SRE\",\"entreprise\":null}"))
                .andExpect(status().isOk());
        relue = relireEquipe(equipeId);
        assertThat(relue.getEntreprise()).isNull();
        assertThat(relue.getProjets()).extracting(Projet::getId).containsExactly(projetId);

        // 5. "entreprise": {id} : nouvelle entreprise, projets conservés
        mockMvc.perform(json(put("/equipe/update"),
                        "{\"id\":" + equipeId + ",\"nom\":\"Alpha 2\",\"specialite\":\"SRE\",\"entreprise\":{\"id\":" + sofrecom + "}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entreprise.nom").value("Sofrecom"));
        relue = relireEquipe(equipeId);
        assertThat(relue.getEntreprise().getId()).isEqualTo(sofrecom);
        assertThat(relue.getProjets()).extracting(Projet::getId).containsExactly(projetId);
    }

    @Test
    @DisplayName("Equipe : créer avec une entreprise inconnue répond 404 (au lieu de 500) et ne crée rien")
    void equipe_creationAvecEntrepriseInconnue() throws Exception {
        long avant = equipeRepository.count();

        mockMvc.perform(json(post("/equipe/add"),
                        "{\"nom\":\"Beta\",\"specialite\":\"QA\",\"entreprise\":{\"id\":999999}}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Entreprise introuvable : id=999999"));
        viderCache();

        assertThat(equipeRepository.count()).isEqualTo(avant);
    }

    @Test
    @DisplayName("Equipe : créer avec \"entreprise\": null crée une équipe sans entreprise")
    void equipe_creationAvecEntrepriseNull() throws Exception {
        long equipeId = idDe(json(post("/equipe/add"),
                "{\"nom\":\"Gamma\",\"specialite\":\"QA\",\"entreprise\":null}"));

        assertThat(relireEquipe(equipeId).getEntreprise()).isNull();
    }

    @Test
    @DisplayName("Equipe : modifier une équipe inconnue répond 404")
    void equipe_modificationInconnue() throws Exception {
        mockMvc.perform(json(put("/equipe/update"), "{\"id\":999999,\"nom\":\"X\",\"specialite\":\"Y\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Equipe introuvable : id=999999"));
    }
}
