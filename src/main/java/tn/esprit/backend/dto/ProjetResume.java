package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Projet;

/**
 * Projet tel qu'il est exposé dans un projet détaillé : {"id": 20, "sujet": "..."}.
 * Les collections du projet (équipes, détails) ne sont jamais publiées : pas de cycle JSON.
 */
public record ProjetResume(Long id, String sujet) {

    public static ProjetResume from(Projet projet) {
        return projet == null ? null : new ProjetResume(projet.getId(), projet.getSujet());
    }
}
