package tn.esprit.backend.service.impl;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backend.dto.EntrepriseRequest;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.exception.RessourceIntrouvableException;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.service.IEntrepriseService;

import java.util.List;

@Service
@AllArgsConstructor
public class EntrepriseServiceImpl implements IEntrepriseService {

    EntrepriseRepository entrepriseRepository;

    @Override
    public Entreprise addEntreprise(EntrepriseRequest request) {
        // Nouvelle entité : un éventuel id reçu est ignoré.
        Entreprise entreprise = new Entreprise();
        copierChamps(request, entreprise);
        return entrepriseRepository.save(entreprise);
    }

    @Override
    public Entreprise updateEntreprise(EntrepriseRequest request) {
        Entreprise existante = trouverEntreprise(request.id());
        copierChamps(request, existante);
        return entrepriseRepository.save(existante); // existante.equipes n'est jamais touché
    }

    @Override
    public void deleteEntreprise(Long id) {
        entrepriseRepository.deleteById(id);
    }

    @Override
    public Entreprise getEntrepriseById(Long id) {
        return entrepriseRepository.findById(id).orElse(null);
    }

    @Override
    public List<Entreprise> getAllEntreprises() {
        return entrepriseRepository.findAll();
    }

    /** Champs modifiables depuis le formulaire. L'identifiant et les équipes sont gérés à part. */
    private static void copierChamps(EntrepriseRequest source, Entreprise cible) {
        cible.setNom(source.nom());
        cible.setAdresse(source.adresse());
    }

    private Entreprise trouverEntreprise(Long entrepriseId) {
        if (entrepriseId == null) {
            throw new RessourceIntrouvableException("Entreprise", null);
        }
        return entrepriseRepository.findById(entrepriseId)
                .orElseThrow(() -> new RessourceIntrouvableException("Entreprise", entrepriseId));
    }
}
