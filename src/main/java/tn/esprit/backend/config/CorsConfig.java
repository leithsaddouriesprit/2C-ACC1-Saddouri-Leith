package tn.esprit.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;
import java.util.List;

/**
 * Politique CORS unique de l'API, à la place des @CrossOrigin("*") des contrôleurs.
 *
 * <p>Origines autorisées : propriété {@code app.cors.allowed-origins}, liste séparée par des virgules
 * (variable d'environnement {@code APP_CORS_ALLOWED_ORIGINS}). Aucun joker n'est accepté.
 * Les requêtes préliminaires OPTIONS sont traitées par Spring MVC à partir de cette configuration.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    /** Préfixes des routes de l'API. "/projet/**" ne couvre pas "/projet-detaille/**" (segments distincts). */
    static final List<String> ROUTES_API = List.of("/entreprise/**", "/equipe/**", "/projet/**", "/projet-detaille/**");

    private static final String[] METHODES = {
            HttpMethod.GET.name(), HttpMethod.POST.name(), HttpMethod.PUT.name(), HttpMethod.DELETE.name()
    };

    /** Seul en-tête non « simple » envoyé par Angular : Content-Type: application/json (POST et PUT). */
    private static final String[] EN_TETES = {HttpHeaders.CONTENT_TYPE};

    private final String[] originesAutorisees;

    public CorsConfig(@Value("${app.cors.allowed-origins}") String[] originesAutorisees) {
        this.originesAutorisees = Arrays.stream(originesAutorisees)
                .map(String::trim)
                .filter(origine -> !origine.isEmpty())
                .toArray(String[]::new);
        if (this.originesAutorisees.length == 0) {
            throw new IllegalStateException("app.cors.allowed-origins doit contenir au moins une origine");
        }
        if (Arrays.stream(this.originesAutorisees).anyMatch(origine -> origine.contains("*"))) {
            throw new IllegalStateException("app.cors.allowed-origins ne doit contenir aucun joker « * »");
        }
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        for (String route : ROUTES_API) {
            registry.addMapping(route)
                    .allowedOrigins(originesAutorisees)
                    .allowedMethods(METHODES)
                    .allowedHeaders(EN_TETES)
                    .allowCredentials(false) // l'application n'utilise ni cookies ni authentification HTTP
                    .maxAge(3600);           // le navigateur peut réutiliser un preflight pendant 1 h
        }
    }
}
