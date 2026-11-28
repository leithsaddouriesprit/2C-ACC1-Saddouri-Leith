package tn.esprit.backend.dto;

/**
 * Corps JSON reçu par POST /entreprise/add et PUT /entreprise/update.
 * Seuls les champs autorisés existent : une clé "equipes" envoyée par un client est ignorée
 * par Jackson et ne peut donc pas modifier les liens existants.
 *
 * @param id identifiant de l'entreprise à modifier (ignoré à la création)
 */
public record EntrepriseRequest(Long id, String nom, String adresse) {
}
