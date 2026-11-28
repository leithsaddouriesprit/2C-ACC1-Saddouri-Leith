package tn.esprit.backend.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.backend.controller.EntrepriseController;
import tn.esprit.backend.service.IEntrepriseService;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN;
import static org.springframework.http.HttpHeaders.ORIGIN;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Garde-fous de CorsConfig et prise en compte de la propriété app.cors.allowed-origins.
 */
class CorsConfigTest {

    @Nested
    @DisplayName("Validation des origines au démarrage")
    class Validation {

        @Test
        @DisplayName("Un joker « * » est refusé : l'application ne démarre pas avec une origine ouverte")
        void joker_refuse() {
            String[] origines = {"*"};

            assertThatThrownBy(() -> new CorsConfig(origines))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("joker");
        }

        @Test
        @DisplayName("Un joker dans un motif d'origine est aussi refusé")
        void jokerDansMotif_refuse() {
            String[] origines = {"http://localhost:4200", "https://*.example.com"};

            assertThatThrownBy(() -> new CorsConfig(origines))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Une liste vide (ou faite d'espaces) est refusée")
        void listeVide_refusee() {
            String[] origines = {" ", ""};

            assertThatThrownBy(() -> new CorsConfig(origines))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("au moins une origine");
        }

        @Test
        @DisplayName("Des origines explicites, espaces autour compris, sont acceptées")
        void originesExplicites_acceptees() {
            String[] origines = {" http://localhost:4200 ", "https://app.example.com"};

            assertThatCode(() -> new CorsConfig(origines)).doesNotThrowAnyException();
        }
    }

    @Nested
    @WebMvcTest(EntrepriseController.class)
    @TestPropertySource(properties = "app.cors.allowed-origins=https://app.example.com, http://localhost:4300")
    @DisplayName("Origines lues depuis app.cors.allowed-origins")
    class Propriete {

        @Autowired
        MockMvc mockMvc;

        @MockitoBean
        IEntrepriseService entrepriseService;

        @Test
        @DisplayName("Chaque origine configurée est autorisée")
        void originesConfigurees_autorisees() throws Exception {
            mockMvc.perform(get("/entreprise/all").header(ORIGIN, "https://app.example.com"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, "https://app.example.com"));
            mockMvc.perform(get("/entreprise/all").header(ORIGIN, "http://localhost:4300"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4300"));
        }

        @Test
        @DisplayName("Une origine absente de la propriété est refusée, y compris localhost:4200")
        void origineNonConfiguree_refusee() throws Exception {
            mockMvc.perform(get("/entreprise/all").header(ORIGIN, "http://localhost:4200"))
                    .andExpect(status().isForbidden());
        }
    }
}
