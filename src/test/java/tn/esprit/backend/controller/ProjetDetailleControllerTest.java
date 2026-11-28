package tn.esprit.backend.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.backend.dto.ProjetDetailleRequest;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.exception.RessourceIntrouvableException;
import tn.esprit.backend.service.IProjetDetailleService;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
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
 * Tests de la couche HTTP de /projet-detaille (service simulé) :
 * lecture du JSON en ProjetDetailleRequest, réponse ProjetDetailleResponse, statuts.
 */
@WebMvcTest(ProjetDetailleController.class)
class ProjetDetailleControllerTest {

    /** Début de corps JSON sans "projet" ; chaque test ajoute la suite puis l'accolade fermante. */
    private static final String CORPS_SANS_PROJET =
            "{\"description\":\"Mise en place de Jenkins\",\"technologie\":\"Jenkins\","
                    + "\"coutProvisoire\":1500.5,\"dateDebut\":\"2026-01-15\"";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    IProjetDetailleService projetDetailleService;

    private static Projet projet() {
        Projet p = new Projet();
        p.setId(20L);
        p.setSujet("Pipeline CI/CD");
        return p;
    }

    private static ProjetDetaille detail(Long id, Projet projet) {
        ProjetDetaille d = new ProjetDetaille();
        d.setId(id);
        d.setDescription("Mise en place de Jenkins");
        d.setTechnologie("Jenkins");
        d.setCoutProvisoire(1500.5);
        d.setDateDebut(LocalDate.of(2026, 1, 15));
        d.setProjet(projet);
        return d;
    }

    private ProjetDetailleRequest requeteRecueParAdd() {
        ArgumentCaptor<ProjetDetailleRequest> captor = ArgumentCaptor.forClass(ProjetDetailleRequest.class);
        verify(projetDetailleService).addProjetDetaille(captor.capture());
        return captor.getValue();
    }

    private ProjetDetailleRequest requeteRecueParUpdate() {
        ArgumentCaptor<ProjetDetailleRequest> captor = ArgumentCaptor.forClass(ProjetDetailleRequest.class);
        verify(projetDetailleService).updateProjetDetaille(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("POST /add sans projet : lit la date ISO et le coût, projet non fourni")
    void add_withoutProjet() throws Exception {
        when(projetDetailleService.addProjetDetaille(any())).thenReturn(detail(1L, null));

        mockMvc.perform(post("/projet-detaille/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPS_SANS_PROJET + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.coutProvisoire").value(1500.5))
                .andExpect(jsonPath("$.dateDebut").value("2026-01-15"))
                .andExpect(jsonPath("$.projet").value(nullValue()));

        ProjetDetailleRequest recue = requeteRecueParAdd();
        assertThat(recue.getDateDebut()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(recue.getCoutProvisoire()).isEqualTo(1500.5);
        assertThat(recue.getTechnologie()).isEqualTo("Jenkins");
        assertThat(recue.projetFourni()).isFalse();
    }

    @Test
    @DisplayName("D1 – POST /add avec projet {id} : la référence arrive au service et la réponse expose {id, sujet}")
    void add_withProjetReference() throws Exception {
        when(projetDetailleService.addProjetDetaille(any())).thenReturn(detail(1L, projet()));

        mockMvc.perform(post("/projet-detaille/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPS_SANS_PROJET + ",\"projet\":{\"id\":20}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projet.id").value(20))
                .andExpect(jsonPath("$.projet.sujet").value("Pipeline CI/CD"));

        ProjetDetailleRequest recue = requeteRecueParAdd();
        assertThat(recue.projetFourni()).isTrue();
        assertThat(recue.getProjet().id()).isEqualTo(20L);
    }

    @Test
    @DisplayName("POST /add avec \"projet\": null : le service reçoit un projet fourni et null")
    void add_withNullProjet() throws Exception {
        when(projetDetailleService.addProjetDetaille(any())).thenReturn(detail(1L, null));

        mockMvc.perform(post("/projet-detaille/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPS_SANS_PROJET + ",\"projet\":null}"))
                .andExpect(status().isOk());

        ProjetDetailleRequest recue = requeteRecueParAdd();
        assertThat(recue.projetFourni()).isTrue();
        assertThat(recue.getProjet()).isNull();
    }

    @Test
    @DisplayName("Le champ technique projetFourni ne peut pas être forcé depuis le JSON")
    void add_cannotForceProjetFourni() throws Exception {
        when(projetDetailleService.addProjetDetaille(any())).thenReturn(detail(1L, null));

        mockMvc.perform(post("/projet-detaille/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPS_SANS_PROJET + ",\"projetFourni\":true}"))
                .andExpect(status().isOk());

        assertThat(requeteRecueParAdd().projetFourni()).isFalse();
    }

    @Test
    @DisplayName("D1 – POST /add avec un projet inconnu : 404 problem+json")
    void add_unknownProjet_returns404() throws Exception {
        when(projetDetailleService.addProjetDetaille(any()))
                .thenThrow(new RessourceIntrouvableException("Projet", 99L));

        mockMvc.perform(post("/projet-detaille/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPS_SANS_PROJET + ",\"projet\":{\"id\":99}}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Projet introuvable : id=99"));
    }

    @Test
    @DisplayName("D1 – GET /get/{id} expose projet {id, sujet} sans les collections du projet (pas de récursion)")
    void getById_exposesProjetSummary() throws Exception {
        Projet projet = projet();
        ProjetDetaille d = detail(1L, projet);
        projet.getProjetsDetailles().add(d); // cycle Projet ↔ ProjetDetaille en mémoire
        when(projetDetailleService.getProjetDetailleById(1L)).thenReturn(d);

        mockMvc.perform(get("/projet-detaille/get/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projet.id").value(20))
                .andExpect(jsonPath("$.projet.sujet").value("Pipeline CI/CD"))
                .andExpect(jsonPath("$.projet.projetsDetailles").doesNotExist())
                .andExpect(jsonPath("$.projet.equipes").doesNotExist());
    }

    @Test
    @DisplayName("PUT /update sans projet : transmet les champs, projet non fourni (lien conservé par le service)")
    void update_withoutProjet() throws Exception {
        ProjetDetaille modifie = detail(1L, projet());
        modifie.setCoutProvisoire(2000.0);
        when(projetDetailleService.updateProjetDetaille(any())).thenReturn(modifie);

        mockMvc.perform(put("/projet-detaille/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":1,"description":"Mise en place de Jenkins","technologie":"Jenkins",
                                 "coutProvisoire":2000,"dateDebut":"2026-01-15"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coutProvisoire").value(2000.0))
                .andExpect(jsonPath("$.projet.id").value(20));

        ProjetDetailleRequest recue = requeteRecueParUpdate();
        assertThat(recue.getId()).isEqualTo(1L);
        assertThat(recue.getCoutProvisoire()).isEqualTo(2000.0);
        assertThat(recue.projetFourni()).isFalse();
    }

    @Test
    @DisplayName("PUT /update avec \"projet\": null : demande de dissociation transmise au service")
    void update_withNullProjet() throws Exception {
        when(projetDetailleService.updateProjetDetaille(any())).thenReturn(detail(1L, null));

        mockMvc.perform(put("/projet-detaille/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":1,"description":"x","technologie":"y","coutProvisoire":1,
                                 "dateDebut":"2026-01-15","projet":null}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projet").value(nullValue()));

        ProjetDetailleRequest recue = requeteRecueParUpdate();
        assertThat(recue.projetFourni()).isTrue();
        assertThat(recue.getProjet()).isNull();
    }

    @Test
    @DisplayName("PUT /update d'un détail inconnu : 404 problem+json")
    void update_unknownDetail_returns404() throws Exception {
        when(projetDetailleService.updateProjetDetaille(any()))
                .thenThrow(new RessourceIntrouvableException("ProjetDetaille", 99L));

        mockMvc.perform(put("/projet-detaille/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":99}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("ProjetDetaille introuvable : id=99"));
    }

    @Test
    @DisplayName("Une date invalide est refusée avec 400 sans appeler le service")
    void add_invalidDate() throws Exception {
        mockMvc.perform(post("/projet-detaille/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"x","technologie":"y","coutProvisoire":1,"dateDebut":"15/01/2026"}"""))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(projetDetailleService);
    }

    @Test
    @DisplayName("DELETE /projet-detaille/delete/{id} supprime et répond 200")
    void deleteById() throws Exception {
        mockMvc.perform(delete("/projet-detaille/delete/7"))
                .andExpect(status().isOk());

        verify(projetDetailleService).deleteProjetDetaille(7L);
    }

    @Test
    @DisplayName("GET /projet-detaille/get/{id} inconnu : 200 avec un corps vide (contrat actuel)")
    void getById_unknown() throws Exception {
        when(projetDetailleService.getProjetDetailleById(99L)).thenReturn(null);

        mockMvc.perform(get("/projet-detaille/get/99"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("GET /projet-detaille/all renvoie un tableau JSON avec le projet de chaque détail")
    void getAll() throws Exception {
        when(projetDetailleService.getAllProjetsDetailles()).thenReturn(List.of(detail(1L, projet()), detail(2L, null)));

        mockMvc.perform(get("/projet-detaille/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].projet.sujet").value("Pipeline CI/CD"))
                .andExpect(jsonPath("$[1].projet").value(nullValue()));
    }

    @Test
    @DisplayName("GET /projet-detaille/by-projet/{id} transmet l'identifiant de projet")
    void getByProjet() throws Exception {
        when(projetDetailleService.getProjetDetaillesByProjet(20L)).thenReturn(List.of(detail(1L, projet())));

        mockMvc.perform(get("/projet-detaille/by-projet/20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].projet.id").value(20));

        verify(projetDetailleService).getProjetDetaillesByProjet(20L);
    }

    @Test
    @DisplayName("PUT /projet-detaille/assign-projet/{detailId}/{projetId} transmet les deux identifiants dans l'ordre")
    void assignProjet() throws Exception {
        when(projetDetailleService.assignProjetDetailleToProjet(1L, 20L)).thenReturn(detail(1L, projet()));

        mockMvc.perform(put("/projet-detaille/assign-projet/1/20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.projet.id").value(20));

        verify(projetDetailleService).assignProjetDetailleToProjet(1L, 20L);
    }

    @Test
    @DisplayName("D4 – assign-projet avec un identifiant inconnu : 404 problem+json explicite")
    void assignProjet_unknownId_returns404() throws Exception {
        when(projetDetailleService.assignProjetDetailleToProjet(1L, 99L))
                .thenThrow(new RessourceIntrouvableException("Projet", 99L));

        mockMvc.perform(put("/projet-detaille/assign-projet/1/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Ressource introuvable"))
                .andExpect(jsonPath("$.detail").value("Projet introuvable : id=99"));
    }
}
