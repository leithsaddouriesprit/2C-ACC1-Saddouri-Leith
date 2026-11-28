package tn.esprit.backend.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backend.repository.EntrepriseRepository;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_MAX_AGE;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD;
import static org.springframework.http.HttpHeaders.ORIGIN;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Politique CORS réellement utilisée : application complète (CorsConfig et propriété
 * app.cors.allowed-origins de la configuration de test), base H2.
 * MockMvc joue le rôle du navigateur en envoyant les en-têtes Origin et Access-Control-Request-*.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CorsApiIntegrationTest {

    private static final String FRONTEND = "http://localhost:4200";
    private static final String AUTRE_ORIGINE = "http://site-malveillant.example";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    EntrepriseRepository entrepriseRepository;

    /** Une route de lecture par contrôleur. */
    static Stream<String> lectures() {
        return Stream.of("/entreprise/all", "/equipe/all", "/projet/all", "/projet-detaille/all");
    }

    /** Écritures réellement envoyées par Angular, au moins une par contrôleur : méthode, route, Content-Type JSON ? */
    static Stream<Arguments> ecritures() {
        return Stream.of(
                Arguments.of("POST", "/entreprise/add", true),
                Arguments.of("PUT", "/entreprise/update", true),
                Arguments.of("PUT", "/equipe/update", true),
                Arguments.of("PUT", "/equipe/assign-entreprise/1/2", false),
                Arguments.of("POST", "/projet/add", true),
                Arguments.of("DELETE", "/projet/delete/1", false),
                Arguments.of("PUT", "/projet-detaille/update", true),
                Arguments.of("PUT", "/projet-detaille/assign-projet/1/2", false));
    }

    @ParameterizedTest(name = "GET {0} depuis localhost:4200")
    @MethodSource("lectures")
    @DisplayName("Lecture depuis le frontend : 200 avec Access-Control-Allow-Origin, sans credentials")
    void lecture_depuisFrontend_autorisee(String route) throws Exception {
        mockMvc.perform(get(route).header(ORIGIN, FRONTEND))
                .andExpect(status().isOk())
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND))
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_CREDENTIALS));
    }

    @ParameterizedTest(name = "preflight {0} {1}")
    @MethodSource("ecritures")
    @DisplayName("Preflight d'une écriture depuis le frontend : accepté avec méthodes, en-têtes et durée")
    void preflight_ecriture_depuisFrontend_accepte(String methode, String route, boolean json) throws Exception {
        var requete = options(route).header(ORIGIN, FRONTEND).header(ACCESS_CONTROL_REQUEST_METHOD, methode);
        if (json) {
            requete = requete.header(ACCESS_CONTROL_REQUEST_HEADERS, "content-type");
        }

        var resultat = mockMvc.perform(requete)
                .andExpect(status().isOk())
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND))
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_METHODS, "GET,POST,PUT,DELETE"))
                .andExpect(header().string(ACCESS_CONTROL_MAX_AGE, "3600"))
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_CREDENTIALS));
        if (json) {
            resultat.andExpect(header().string(ACCESS_CONTROL_ALLOW_HEADERS, "content-type"));
        }
    }

    @ParameterizedTest(name = "GET {0} depuis une autre origine")
    @MethodSource("lectures")
    @DisplayName("Origine non autorisée : 403 sans Access-Control-Allow-Origin")
    void lecture_autreOrigine_refusee(String route) throws Exception {
        mockMvc.perform(get(route).header(ORIGIN, AUTRE_ORIGINE))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @ParameterizedTest(name = "preflight {0} {1} depuis une autre origine")
    @MethodSource("ecritures")
    @DisplayName("Preflight depuis une origine non autorisée : 403")
    void preflight_autreOrigine_refuse(String methode, String route, boolean json) throws Exception {
        mockMvc.perform(options(route).header(ORIGIN, AUTRE_ORIGINE).header(ACCESS_CONTROL_REQUEST_METHOD, methode))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    @DisplayName("Écriture directe depuis une origine non autorisée : 403 et rien n'est créé")
    void ecriture_autreOrigine_refuseeSansEffet() throws Exception {
        long avant = entrepriseRepository.count();

        mockMvc.perform(post("/entreprise/add").header(ORIGIN, AUTRE_ORIGINE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"Intrus\",\"adresse\":\"?\"}"))
                .andExpect(status().isForbidden());

        assertThat(entrepriseRepository.count()).isEqualTo(avant);
    }

    @ParameterizedTest(name = "preflight {0} sur /entreprise/update")
    @ValueSource(strings = {"PATCH", "HEAD", "TRACE"})
    @DisplayName("Méthode non autorisée par la politique : preflight refusé (403)")
    void preflight_methodeNonAutorisee_refuse(String methode) throws Exception {
        mockMvc.perform(options("/entreprise/update").header(ORIGIN, FRONTEND)
                        .header(ACCESS_CONTROL_REQUEST_METHOD, methode))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    @DisplayName("En-tête non nécessaire seul (Authorization) : preflight refusé (403)")
    void preflight_enTeteNonAutorise_refuse() throws Exception {
        mockMvc.perform(options("/equipe/update").header(ORIGIN, FRONTEND)
                        .header(ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.PUT.name())
                        .header(ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    @DisplayName("En-têtes mélangés : seul content-type est autorisé, le navigateur bloquera Authorization")
    void preflight_enTetesMelanges_seulContentTypeAutorise() throws Exception {
        // Spring renvoie le sous-ensemble autorisé (200) ; c'est le navigateur qui refuse ensuite
        // la vraie requête, car "authorization" n'apparaît pas dans Access-Control-Allow-Headers.
        mockMvc.perform(options("/equipe/update").header(ORIGIN, FRONTEND)
                        .header(ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.PUT.name())
                        .header(ACCESS_CONTROL_REQUEST_HEADERS, "content-type, authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_HEADERS, "content-type"));
    }

    @ParameterizedTest(name = "GET {0} sans Origin")
    @MethodSource("lectures")
    @DisplayName("Requête sans Origin (outil, test, même origine) : fonctionnement habituel, aucun en-tête CORS")
    void requeteSansOrigin_inchangee(String route) throws Exception {
        mockMvc.perform(get(route))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    @DisplayName("Écriture sans Origin : fonctionnement habituel")
    void ecritureSansOrigin_inchangee() throws Exception {
        long avant = entrepriseRepository.count();

        mockMvc.perform(post("/entreprise/add")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"Esprit\",\"adresse\":\"Tunis\"}"))
                .andExpect(status().isOk());

        assertThat(entrepriseRepository.count()).isEqualTo(avant + 1);
    }
}
