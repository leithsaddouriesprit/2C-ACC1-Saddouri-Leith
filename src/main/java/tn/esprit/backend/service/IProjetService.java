package tn.esprit.backend.service;

import tn.esprit.backend.dto.ProjetRequest;
import tn.esprit.backend.entity.Projet;

import java.util.List;

public interface IProjetService {
    Projet addProjet(ProjetRequest request);
    Projet updateProjet(ProjetRequest request);
    void deleteProjet(Long id);
    Projet getProjetById(Long id);
    List<Projet> getAllProjets();
}
