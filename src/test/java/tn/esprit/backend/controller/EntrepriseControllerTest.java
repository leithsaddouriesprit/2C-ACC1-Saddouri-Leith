package tn.esprit.backend.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.service.IEntrepriseService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de la couche HTTP de /entreprise : routes, méthodes, JSON et statuts.
 * Seul le contrôleur est chargé ; le service est un mock.
 */
@WebMvcTest(EntrepriseController.class)
class EntrepriseControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    IEntrepriseService entrepriseService;

    private static Entreprise entreprise(Long id, String nom, String adresse) {
        Entreprise e = new Entreprise();
        e.setId(id);
        e.setNom(nom);
        e.setAdresse(adresse);
        return e;
    }

    @Test
    @DisplayName("POST /entreprise/add lit le JSON, appelle le service et renvoie l'entreprise créée")
    void add() throws Exception {
        when(entrepriseService.addEntreprise(any())).thenReturn(entreprise(1L, "Esprit", "Tunis"));

        mockMvc.perform(post("/entreprise/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Esprit","adresse":"Tunis"}"""))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nom").value("Esprit"))
                .andExpect(jsonPath("$.adresse").value("Tunis"))
                // La collection equipes est annotée @JsonIgnore : elle ne doit pas sortir.
                .andExpect(jsonPath("$.equipes").doesNotExist());

        ArgumentCaptor<Entreprise> captor = ArgumentCaptor.forClass(Entreprise.class);
        verify(entrepriseService).addEntreprise(captor.capture());
        assertThat(captor.getValue().getId()).isNull();
        assertThat(captor.getValue().getNom()).isEqualTo("Esprit");
        assertThat(captor.getValue().getAdresse()).isEqualTo("Tunis");
    }

    @Test
    @DisplayName("PUT /entreprise/update transmet l'identifiant et les champs modifiés")
    void update() throws Exception {
        when(entrepriseService.updateEntreprise(any())).thenReturn(entreprise(1L, "Esprit Ghazala", "Ariana"));

        mockMvc.perform(put("/entreprise/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":1,"nom":"Esprit Ghazala","adresse":"Ariana"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Esprit Ghazala"));

        ArgumentCaptor<Entreprise> captor = ArgumentCaptor.forClass(Entreprise.class);
        verify(entrepriseService).updateEntreprise(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(1L);
        assertThat(captor.getValue().getAdresse()).isEqualTo("Ariana");
    }

    @Test
    @DisplayName("DELETE /entreprise/delete/{id} supprime et répond 200 sans contenu")
    void deleteById() throws Exception {
        mockMvc.perform(delete("/entreprise/delete/5"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(entrepriseService).deleteEntreprise(5L);
    }

    @Test
    @DisplayName("GET /entreprise/get/{id} renvoie l'entreprise demandée")
    void getById() throws Exception {
        when(entrepriseService.getEntrepriseById(1L)).thenReturn(entreprise(1L, "Esprit", "Tunis"));

        mockMvc.perform(get("/entreprise/get/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nom").value("Esprit"));
    }

    @Test
    @DisplayName("GET /entreprise/get/{id} inconnu : 200 avec un corps vide (contrat actuel)")
    void getById_unknown() throws Exception {
        when(entrepriseService.getEntrepriseById(99L)).thenReturn(null);

        mockMvc.perform(get("/entreprise/get/99"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("GET /entreprise/all renvoie un tableau JSON")
    void getAll() throws Exception {
        when(entrepriseService.getAllEntreprises()).thenReturn(List.of(
                entreprise(1L, "Esprit", "Tunis"),
                entreprise(2L, "Sofrecom", "Lac 2")));

        mockMvc.perform(get("/entreprise/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nom").value("Esprit"))
                .andExpect(jsonPath("$[1].nom").value("Sofrecom"));
    }

    @Test
    @DisplayName("Un identifiant non numérique est refusé avec 400")
    void getById_invalidId() throws Exception {
        mockMvc.perform(get("/entreprise/get/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(entrepriseService);
    }

    @Test
    @DisplayName("Un JSON mal formé est refusé avec 400 sans appeler le service")
    void add_malformedJson() throws Exception {
        mockMvc.perform(post("/entreprise/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(entrepriseService);
    }

    @Test
    @DisplayName("Une mauvaise méthode HTTP sur une route existante répond 405")
    void wrongMethod() throws Exception {
        mockMvc.perform(get("/entreprise/add"))
                .andExpect(status().isMethodNotAllowed());
    }
}
