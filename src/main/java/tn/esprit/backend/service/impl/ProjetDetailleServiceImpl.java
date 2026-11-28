package tn.esprit.backend.service.impl;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backend.dto.ProjetDetailleRequest;
import tn.esprit.backend.dto.ProjetRef;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.exception.RessourceIntrouvableException;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.IProjetDetailleService;

import java.util.List;

@Service
@AllArgsConstructor
public class ProjetDetailleServiceImpl implements IProjetDetailleService {

    ProjetDetailleRepository projetDetailleRepository;
    ProjetRepository projetRepository;

    @Override
    public ProjetDetaille addProjetDetaille(ProjetDetailleRequest request) {
        // Recherche du projet avant toute création : un identifiant inconnu n'enregistre rien.
        Projet projet = resoudreProjet(request.getProjet());

        ProjetDetaille projetDetaille = new ProjetDetaille();
        copierChamps(request, projetDetaille);
        projetDetaille.setProjet(projet);
        return projetDetailleRepository.save(projetDetaille);
    }

    @Override
    public ProjetDetaille updateProjetDetaille(ProjetDetailleRequest request) {
        ProjetDetaille existant = trouverProjetDetaille(request.getId());
        // "projet" absent : on garde le lien actuel ; null : dissociation ; {id} : nouveau lien.
        // Toutes les recherches ont lieu avant la première modification de l'entité.
        Projet projet = request.projetFourni() ? resoudreProjet(request.getProjet()) : existant.getProjet();

        copierChamps(request, existant);
        existant.setProjet(projet);
        return projetDetailleRepository.save(existant);
    }

    @Override
    public void deleteProjetDetaille(Long id) {
        projetDetailleRepository.deleteById(id);
    }

    @Override
    public ProjetDetaille getProjetDetailleById(Long id) {
        return projetDetailleRepository.findById(id).orElse(null);
    }

    @Override
    public List<ProjetDetaille> getAllProjetsDetailles() {
        return projetDetailleRepository.findAll();
    }

    @Override
    public List<ProjetDetaille> getProjetDetaillesByProjet(Long projetId) {
        return projetDetailleRepository.findByProjetId(projetId);
    }

    @Override
    public ProjetDetaille assignProjetDetailleToProjet(Long projetDetailleId, Long projetId) {
        ProjetDetaille projetDetaille = trouverProjetDetaille(projetDetailleId);
        Projet projet = trouverProjet(projetId);
        projetDetaille.setProjet(projet);
        return projetDetailleRepository.save(projetDetaille);
    }

    /** Champs modifiables depuis le formulaire. L'identifiant et le projet sont gérés à part. */
    private static void copierChamps(ProjetDetailleRequest source, ProjetDetaille cible) {
        cible.setDescription(source.getDescription());
        cible.setTechnologie(source.getTechnologie());
        cible.setCoutProvisoire(source.getCoutProvisoire());
        cible.setDateDebut(source.getDateDebut());
    }

    /** null (pas de projet) reste null ; une référence doit désigner un projet existant. */
    private Projet resoudreProjet(ProjetRef ref) {
        return ref == null ? null : trouverProjet(ref.id());
    }

    private Projet trouverProjet(Long projetId) {
        if (projetId == null) {
            throw new RessourceIntrouvableException("Projet", null);
        }
        return projetRepository.findById(projetId)
                .orElseThrow(() -> new RessourceIntrouvableException("Projet", projetId));
    }

    private ProjetDetaille trouverProjetDetaille(Long projetDetailleId) {
        if (projetDetailleId == null) {
            throw new RessourceIntrouvableException("ProjetDetaille", null);
        }
        return projetDetailleRepository.findById(projetDetailleId)
                .orElseThrow(() -> new RessourceIntrouvableException("ProjetDetaille", projetDetailleId));
    }
}
