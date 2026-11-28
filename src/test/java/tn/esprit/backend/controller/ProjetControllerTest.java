package tn.esprit.backend.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.service.IProjetService;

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
 * Tests de la couche HTTP de /projet (service simulé).
 */
@WebMvcTest(ProjetController.class)
class ProjetControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    IProjetService projetService;

    private static Projet projet(Long id, String sujet) {
        Projet p = new Projet();
        p.setId(id);
        p.setSujet(sujet);
        return p;
    }

    @Test
    @DisplayName("POST /projet/add crée le projet et ne publie pas ses collections")
    void add() throws Exception {
        when(projetService.addProjet(any())).thenReturn(projet(1L, "Pipeline CI/CD"));

        mockMvc.perform(post("/projet/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sujet":"Pipeline CI/CD"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sujet").value("Pipeline CI/CD"))
                .andExpect(jsonPath("$.equipes").doesNotExist())
                .andExpect(jsonPath("$.projetsDetailles").doesNotExist());

        ArgumentCaptor<Projet> captor = ArgumentCaptor.forClass(Projet.class);
        verify(projetService).addProjet(captor.capture());
        assertThat(captor.getValue().getSujet()).isEqualTo("Pipeline CI/CD");
    }

    @Test
    @DisplayName("PUT /projet/update transmet l'identifiant et le sujet")
    void update() throws Exception {
        when(projetService.updateProjet(any())).thenReturn(projet(1L, "Supervision"));

        mockMvc.perform(put("/projet/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":1,"sujet":"Supervision"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sujet").value("Supervision"));

        ArgumentCaptor<Projet> captor = ArgumentCaptor.forClass(Projet.class);
        verify(projetService).updateProjet(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("DELETE /projet/delete/{id} supprime et répond 200")
    void deleteById() throws Exception {
        mockMvc.perform(delete("/projet/delete/3"))
                .andExpect(status().isOk());

        verify(projetService).deleteProjet(3L);
    }

    @Test
    @DisplayName("GET /projet/get/{id} renvoie le projet, ou 200 vide s'il est inconnu (contrat actuel)")
    void getById() throws Exception {
        when(projetService.getProjetById(1L)).thenReturn(projet(1L, "Pipeline CI/CD"));

        mockMvc.perform(get("/projet/get/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sujet").value("Pipeline CI/CD"));
        mockMvc.perform(get("/projet/get/99"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("GET /projet/all renvoie un tableau JSON")
    void getAll() throws Exception {
        when(projetService.getAllProjets()).thenReturn(List.of(projet(1L, "A"), projet(2L, "B")));

        mockMvc.perform(get("/projet/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].sujet").value("B"));
    }

    @Test
    @DisplayName("Une mauvaise méthode HTTP répond 405")
    void wrongMethod() throws Exception {
        mockMvc.perform(post("/projet/all"))
                .andExpect(status().isMethodNotAllowed());
    }
}
