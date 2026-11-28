package tn.esprit.backend.dto;

import tn.esprit.backend.entity.ProjetDetaille;

import java.time.LocalDate;

/**
 * Projet détaillé renvoyé par l'API. Mêmes champs qu'avant, plus "projet": {id, sujet} (ou null).
 */
public record ProjetDetailleResponse(
        Long id,
        String description,
        String technologie,
        Double coutProvisoire,
        LocalDate dateDebut,
        ProjetResume projet) {

    /** Renvoie null pour une entité null : GET /get/{id} inconnu garde sa réponse 200 vide. */
    public static ProjetDetailleResponse from(ProjetDetaille detail) {
        if (detail == null) {
            return null;
        }
        return new ProjetDetailleResponse(
                detail.getId(),
                detail.getDescription(),
                detail.getTechnologie(),
                detail.getCoutProvisoire(),
                detail.getDateDebut(),
                ProjetResume.from(detail.getProjet()));
    }
}
