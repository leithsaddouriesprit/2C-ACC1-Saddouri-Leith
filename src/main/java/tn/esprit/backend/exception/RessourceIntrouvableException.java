package tn.esprit.backend.exception;

/**
 * Levée lorsqu'une entité référencée par son identifiant n'existe pas.
 * Traduite en HTTP 404 par {@link ApiExceptionHandler}.
 */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String ressource, Long id) {
        super(ressource + " introuvable : id=" + id);
    }
}
