package tn.esprit.backend.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.backend.dto.EquipeRequest;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.exception.RessourceIntrouvableException;
import tn.esprit.backend.service.IEquipeService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de la couche HTTP de /equipe, y compris la recherche par entreprise
 * et les routes d'affectation (service simulé).
 */
@WebMvcTest(EquipeController.class)
class EquipeControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    IEquipeService equipeService;

    private static Equipe equipe(Long id, String nom, Entreprise entreprise) {
        Equipe e = new Equipe();
        e.setId(id);
        e.setNom(nom);
        e.setSpecialite("DevOps");
        e.setEntreprise(entreprise);
        return e;
    }

    private static Entreprise entreprise() {
        Entreprise e = new Entreprise();
        e.setId(10L);
        e.setNom("Esprit");
        e.setAdresse("Tunis");
        return e;
    }

    private EquipeRequest requeteRecueParAdd() {
        ArgumentCaptor<EquipeRequest> captor = ArgumentCaptor.forClass(EquipeRequest.class);
        verify(equipeService).addEquipe(captor.capture());
        return captor.getValue();
    }

    private EquipeRequest requeteRecueParUpdate() {
        ArgumentCaptor<EquipeRequest> captor = ArgumentCaptor.forClass(EquipeRequest.class);
        verify(equipeService).updateEquipe(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("POST /equipe/add avec entreprise {id} : la référence arrive au service, réponse au format inchangé")
    void add_withEntrepriseReference() throws Exception {
        when(equipeService.addEquipe(any())).thenReturn(equipe(1L, "Alpha", entreprise()));

        mockMvc.perform(post("/equipe/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Alpha","specialite":"DevOps","entreprise":{"id":10}}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.entreprise.id").value(10))
                .andExpect(jsonPath("$.entreprise.nom").value("Esprit"))
                .andExpect(jsonPath("$.entreprise.adresse").value("Tunis"))
                // Collections @JsonIgnore : ni projets de l'équipe, ni équipes de l'entreprise.
                .andExpect(jsonPath("$.projets").doesNotExist())
                .andExpect(jsonPath("$.entreprise.equipes").doesNotExist());

        EquipeRequest recue = requeteRecueParAdd();
        assertThat(recue.getNom()).isEqualTo("Alpha");
        assertThat(recue.getSpecialite()).isEqualTo("DevOps");
        assertThat(recue.entrepriseFournie()).isTrue();
        assertThat(recue.getEntreprise().id()).isEqualTo(10L);
    }

    @Test
    @DisplayName("POST /equipe/add sans clé entreprise : entreprise non fournie")
    void add_withoutEntreprise() throws Exception {
        when(equipeService.addEquipe(any())).thenReturn(equipe(2L, "Beta", null));

        mockMvc.perform(post("/equipe/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Beta","specialite":"Backend"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entreprise").doesNotExist());

        EquipeRequest recue = requeteRecueParAdd();
        assertThat(recue.entrepriseFournie()).isFalse();
        assertThat(recue.getEntreprise()).isNull();
    }

    @Test
    @DisplayName("POST /equipe/add avec \"entreprise\": null : entreprise fournie et null")
    void add_withNullEntreprise() throws Exception {
        when(equipeService.addEquipe(any())).thenReturn(equipe(2L, "Beta", null));

        mockMvc.perform(post("/equipe/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Beta","specialite":"Backend","entreprise":null}"""))
                .andExpect(status().isOk());

        EquipeRequest recue = requeteRecueParAdd();
        assertThat(recue.entrepriseFournie()).isTrue();
        assertThat(recue.getEntreprise()).isNull();
    }

    @Test
    @DisplayName("Le champ technique entrepriseFournie ne peut pas être forcé depuis le JSON")
    void add_cannotForceEntrepriseFournie() throws Exception {
        when(equipeService.addEquipe(any())).thenReturn(equipe(2L, "Beta", null));

        mockMvc.perform(post("/equipe/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Beta","specialite":"Backend","entrepriseFournie":true}"""))
                .andExpect(status().isOk());

        assertThat(requeteRecueParAdd().entrepriseFournie()).isFalse();
    }

    @Test
    @DisplayName("POST /equipe/add avec une entreprise inconnue : 404 problem+json")
    void add_unknownEntreprise_returns404() throws Exception {
        when(equipeService.addEquipe(any())).thenThrow(new RessourceIntrouvableException("Entreprise", 99L));

        mockMvc.perform(post("/equipe/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Beta","specialite":"Backend","entreprise":{"id":99}}"""))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Entreprise introuvable : id=99"));
    }

    @Test
    @DisplayName("PUT /equipe/update avec entreprise {id} : identifiant, champs et référence transmis")
    void update_withEntreprise() throws Exception {
        when(equipeService.updateEquipe(any())).thenReturn(equipe(1L, "Alpha 2", entreprise()));

        mockMvc.perform(put("/equipe/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":1,"nom":"Alpha 2","specialite":"DevOps","entreprise":{"id":10}}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Alpha 2"))
                .andExpect(jsonPath("$.entreprise.nom").value("Esprit"));

        EquipeRequest recue = requeteRecueParUpdate();
        assertThat(recue.getId()).isEqualTo(1L);
        assertThat(recue.entrepriseFournie()).isTrue();
        assertThat(recue.getEntreprise().id()).isEqualTo(10L);
    }

    @Test
    @DisplayName("PUT /equipe/update sans clé entreprise : non fournie (le service conserve l'entreprise)")
    void update_withoutEntreprise() throws Exception {
        when(equipeService.updateEquipe(any())).thenReturn(equipe(1L, "Alpha 2", entreprise()));

        mockMvc.perform(put("/equipe/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":1,"nom":"Alpha 2","specialite":"DevOps"}"""))
                .andExpect(status().isOk());

        assertThat(requeteRecueParUpdate().entrepriseFournie()).isFalse();
    }

    @Test
    @DisplayName("PUT /equipe/update avec \"entreprise\": null : demande de dissociation transmise")
    void update_withNullEntreprise() throws Exception {
        when(equipeService.updateEquipe(any())).thenReturn(equipe(1L, "Alpha 2", null));

        mockMvc.perform(put("/equipe/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":1,"nom":"Alpha 2","specialite":"DevOps","entreprise":null}"""))
                .andExpect(status().isOk());

        EquipeRequest recue = requeteRecueParUpdate();
        assertThat(recue.entrepriseFournie()).isTrue();
        assertThat(recue.getEntreprise()).isNull();
    }

    @Test
    @DisplayName("PUT /equipe/update avec une entreprise inconnue : 404 problem+json")
    void update_unknownEntreprise_returns404() throws Exception {
        when(equipeService.updateEquipe(any())).thenThrow(new RessourceIntrouvableException("Entreprise", 99L));

        mockMvc.perform(put("/equipe/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":1,"nom":"Alpha 2","specialite":"DevOps","entreprise":{"id":99}}"""))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Entreprise introuvable : id=99"));
    }

    @Test
    @DisplayName("DELETE /equipe/delete/{id} supprime et répond 200")
    void deleteById() throws Exception {
        mockMvc.perform(delete("/equipe/delete/4"))
                .andExpect(status().isOk());

        verify(equipeService).deleteEquipe(4L);
    }

    @Test
    @DisplayName("GET /equipe/get/{id} renvoie l'équipe, ou 200 vide si inconnue (contrat actuel)")
    void getById() throws Exception {
        when(equipeService.getEquipeById(1L)).thenReturn(equipe(1L, "Alpha", null));

        mockMvc.perform(get("/equipe/get/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Alpha"));
        mockMvc.perform(get("/equipe/get/99"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("GET /equipe/all renvoie un tableau JSON")
    void getAll() throws Exception {
        when(equipeService.getAllEquipes()).thenReturn(List.of(equipe(1L, "Alpha", entreprise()), equipe(2L, "Beta", null)));

        mockMvc.perform(get("/equipe/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].entreprise.nom").value("Esprit"));
    }

    @Test
    @DisplayName("GET /equipe/by-entreprise/{id} transmet l'identifiant d'entreprise")
    void getByEntreprise() throws Exception {
        when(equipeService.getEquipesByEntreprise(10L)).thenReturn(List.of(equipe(1L, "Alpha", entreprise())));

        mockMvc.perform(get("/equipe/by-entreprise/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Alpha"));

        verify(equipeService).getEquipesByEntreprise(10L);
    }

    @Test
    @DisplayName("PUT /equipe/assign-entreprise/{equipeId}/{entrepriseId} transmet les deux identifiants dans l'ordre")
    void assignEntreprise() throws Exception {
        when(equipeService.assignEquipeToEntreprise(1L, 10L)).thenReturn(equipe(1L, "Alpha", entreprise()));

        mockMvc.perform(put("/equipe/assign-entreprise/1/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entreprise.id").value(10));

        verify(equipeService).assignEquipeToEntreprise(1L, 10L);
    }

    @Test
    @DisplayName("PUT /equipe/assign-projet/{equipeId}/{projetId} transmet les deux identifiants dans l'ordre")
    void assignProjet() throws Exception {
        when(equipeService.assignEquipeToProjet(1L, 20L)).thenReturn(equipe(1L, "Alpha", null));

        mockMvc.perform(put("/equipe/assign-projet/1/20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(equipeService).assignEquipeToProjet(1L, 20L);
    }

    @Test
    @DisplayName("D4 – assign-entreprise avec un identifiant inconnu : 404 problem+json explicite")
    void assignEntreprise_unknownId_returns404() throws Exception {
        when(equipeService.assignEquipeToEntreprise(1L, 99L))
                .thenThrow(new RessourceIntrouvableException("Entreprise", 99L));

        mockMvc.perform(put("/equipe/assign-entreprise/1/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Ressource introuvable"))
                .andExpect(jsonPath("$.detail").value("Entreprise introuvable : id=99"));
    }

    @Test
    @DisplayName("D4 – assign-projet avec une équipe inconnue : 404 problem+json explicite")
    void assignProjet_unknownId_returns404() throws Exception {
        when(equipeService.assignEquipeToProjet(99L, 20L))
                .thenThrow(new RessourceIntrouvableException("Equipe", 99L));

        mockMvc.perform(put("/equipe/assign-projet/99/20"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Equipe introuvable : id=99"));
    }

    @Test
    @DisplayName("Les routes d'affectation n'acceptent que PUT (405 en POST)")
    void assignEntreprise_wrongMethod() throws Exception {
        mockMvc.perform(post("/equipe/assign-entreprise/1/10"))
                .andExpect(status().isMethodNotAllowed());
    }
}
