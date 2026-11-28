package tn.esprit.backend.dto;

import java.time.LocalDate;

/**
 * Corps JSON reçu par POST /projet-detaille/add et PUT /projet-detaille/update.
 *
 * <p>Le champ "projet" a trois états, que Jackson distingue grâce au setter :
 * <ul>
 *   <li>absent du JSON : setProjet n'est pas appelé, projetFourni() == false (conserver le lien) ;</li>
 *   <li>"projet": null : setProjet(null) est appelé, projetFourni() == true (dissocier) ;</li>
 *   <li>"projet": {"id": 20} : projetFourni() == true et getProjet().id() == 20 (associer).</li>
 * </ul>
 * projetFourni() n'est pas un accesseur JavaBean : Jackson ne le lit ni ne l'écrit.
 */
public class ProjetDetailleRequest {

    private Long id;
    private String description;
    private String technologie;
    private Double coutProvisoire;
    private LocalDate dateDebut;
    private ProjetRef projet;
    private boolean projetFourni;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTechnologie() {
        return technologie;
    }

    public void setTechnologie(String technologie) {
        this.technologie = technologie;
    }

    public Double getCoutProvisoire() {
        return coutProvisoire;
    }

    public void setCoutProvisoire(Double coutProvisoire) {
        this.coutProvisoire = coutProvisoire;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public ProjetRef getProjet() {
        return projet;
    }

    public void setProjet(ProjetRef projet) {
        this.projet = projet;
        this.projetFourni = true;
    }

    public boolean projetFourni() {
        return projetFourni;
    }
}
