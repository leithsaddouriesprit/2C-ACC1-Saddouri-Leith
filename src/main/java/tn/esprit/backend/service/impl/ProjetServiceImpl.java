package tn.esprit.backend.service.impl;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backend.dto.ProjetRequest;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.exception.RessourceIntrouvableException;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.IProjetService;

import java.util.List;

@Service
@AllArgsConstructor
public class ProjetServiceImpl implements IProjetService {

    ProjetRepository projetRepository;

    @Override
    public Projet addProjet(ProjetRequest request) {
        // Nouvelle entité : un éventuel id reçu est ignoré.
        Projet projet = new Projet();
        copierChamps(request, projet);
        return projetRepository.save(projet);
    }

    @Override
    public Projet updateProjet(ProjetRequest request) {
        Projet existant = trouverProjet(request.id());
        copierChamps(request, existant);
        return projetRepository.save(existant); // equipes et projetsDetailles ne sont jamais touchés
    }

    @Override
    public void deleteProjet(Long id) {
        projetRepository.deleteById(id);
    }

    @Override
    public Projet getProjetById(Long id) {
        return projetRepository.findById(id).orElse(null);
    }

    @Override
    public List<Projet> getAllProjets() {
        return projetRepository.findAll();
    }

    /** Champ modifiable depuis le formulaire. L'identifiant et les associations sont gérés à part. */
    private static void copierChamps(ProjetRequest source, Projet cible) {
        cible.setSujet(source.sujet());
    }

    private Projet trouverProjet(Long projetId) {
        if (projetId == null) {
            throw new RessourceIntrouvableException("Projet", null);
        }
        return projetRepository.findById(projetId)
                .orElseThrow(() -> new RessourceIntrouvableException("Projet", projetId));
    }
}
