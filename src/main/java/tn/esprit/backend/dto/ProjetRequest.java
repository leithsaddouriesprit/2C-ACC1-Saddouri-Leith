package tn.esprit.backend.dto;

/**
 * Corps JSON reçu par POST /projet/add et PUT /projet/update.
 * Seuls les champs autorisés existent : des clés "equipes" ou "projetsDetailles" envoyées
 * par un client sont ignorées par Jackson et ne peuvent donc pas modifier les liens existants.
 *
 * @param id identifiant du projet à modifier (ignoré à la création)
 */
public record ProjetRequest(Long id, String sujet) {
}
