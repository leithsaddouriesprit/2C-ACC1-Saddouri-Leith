package tn.esprit.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduit les exceptions métier en réponses HTTP explicites, au format standard
 * "problem+json" (RFC 9457) : {"status":404,"title":"Ressource introuvable","detail":"..."}.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ProblemDetail ressourceIntrouvable(RessourceIntrouvableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Ressource introuvable");
        return problem;
    }
}
