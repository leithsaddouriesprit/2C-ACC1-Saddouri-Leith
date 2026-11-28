package tn.esprit.backend.dto;

/**
 * Corps JSON reçu par POST /equipe/add et PUT /equipe/update.
 * La réponse reste l'entité Equipe : son format JSON ne change pas.
 *
 * <p>Le champ "entreprise" a trois états, que Jackson distingue grâce au setter :
 * <ul>
 *   <li>absent du JSON : setEntreprise n'est pas appelé, entrepriseFournie() == false ;</li>
 *   <li>"entreprise": null : setEntreprise(null) est appelé, entrepriseFournie() == true ;</li>
 *   <li>"entreprise": {"id": 10} : entrepriseFournie() == true et getEntreprise().id() == 10.</li>
 * </ul>
 * En modification : absent = conserver, null = dissocier, {id} = affecter.
 * En création : absent ou null = sans entreprise.
 * Il n'y a pas de champ "projets" : les projets d'une équipe ne se modifient que par assign-projet.
 * entrepriseFournie() n'est pas un accesseur JavaBean : Jackson ne le lit ni ne l'écrit.
 */
public class EquipeRequest {

    private Long id;
    private String nom;
    private String specialite;
    private EntrepriseRef entreprise;
    private boolean entrepriseFournie;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getSpecialite() {
        return specialite;
    }

    public void setSpecialite(String specialite) {
        this.specialite = specialite;
    }

    public EntrepriseRef getEntreprise() {
        return entreprise;
    }

    public void setEntreprise(EntrepriseRef entreprise) {
        this.entreprise = entreprise;
        this.entrepriseFournie = true;
    }

    public boolean entrepriseFournie() {
        return entrepriseFournie;
    }
}
