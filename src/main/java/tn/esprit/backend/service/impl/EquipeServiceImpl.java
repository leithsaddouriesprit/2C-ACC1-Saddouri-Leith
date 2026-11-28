package tn.esprit.backend.service.impl;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backend.dto.EntrepriseRef;
import tn.esprit.backend.dto.EquipeRequest;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.exception.RessourceIntrouvableException;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.IEquipeService;

import java.util.List;

@Service
@AllArgsConstructor
public class EquipeServiceImpl implements IEquipeService {

    EquipeRepository equipeRepository;
    EntrepriseRepository entrepriseRepository;
    ProjetRepository projetRepository;

    @Override
    public Equipe addEquipe(EquipeRequest request) {
        // Absent ou null : sans entreprise. {id} inconnu : 404 avant toute création.
        Entreprise entreprise = resoudreEntreprise(request.getEntreprise());

        Equipe equipe = new Equipe();
        copierChamps(request, equipe);
        equipe.setEntreprise(entreprise);
        return equipeRepository.save(equipe);
    }

    @Override
    public Equipe updateEquipe(EquipeRequest request) {
        Equipe existante = trouverEquipe(request.getId());
        // "entreprise" absent : on garde ; null : dissociation ; {id} : nouvelle entreprise.
        // Toutes les recherches ont lieu avant la première modification de l'entité.
        Entreprise entreprise = request.entrepriseFournie()
                ? resoudreEntreprise(request.getEntreprise())
                : existante.getEntreprise();

        copierChamps(request, existante);
        existante.setEntreprise(entreprise);
        return equipeRepository.save(existante); // existante.projets n'est jamais touché
    }

    @Override
    public void deleteEquipe(Long id) {
        equipeRepository.deleteById(id);
    }

    @Override
    public Equipe getEquipeById(Long id) {
        return equipeRepository.findById(id).orElse(null);
    }

    @Override
    public List<Equipe> getAllEquipes() {
        return equipeRepository.findAll();
    }

    @Override
    public List<Equipe> getEquipesByEntreprise(Long entrepriseId) {
        return equipeRepository.findByEntrepriseId(entrepriseId);
    }

    @Override
    public Equipe assignEquipeToEntreprise(Long equipeId, Long entrepriseId) {
        Equipe equipe = trouverEquipe(equipeId);
        Entreprise entreprise = trouverEntreprise(entrepriseId);
        equipe.setEntreprise(entreprise);
        return equipeRepository.save(equipe);
    }

    @Override
    public Equipe assignEquipeToProjet(Long equipeId, Long projetId) {
        Equipe equipe = trouverEquipe(equipeId);
        Projet projet = projetRepository.findById(projetId)
                .orElseThrow(() -> new RessourceIntrouvableException("Projet", projetId));
        equipe.getProjets().add(projet);
        return equipeRepository.save(equipe);
    }

    /** Champs modifiables depuis le formulaire. L'identifiant et l'entreprise sont gérés à part. */
    private static void copierChamps(EquipeRequest source, Equipe cible) {
        cible.setNom(source.getNom());
        cible.setSpecialite(source.getSpecialite());
    }

    /** null (pas d'entreprise) reste null ; une référence doit désigner une entreprise existante. */
    private Entreprise resoudreEntreprise(EntrepriseRef ref) {
        return ref == null ? null : trouverEntreprise(ref.id());
    }

    private Equipe trouverEquipe(Long equipeId) {
        if (equipeId == null) {
            throw new RessourceIntrouvableException("Equipe", null);
        }
        return equipeRepository.findById(equipeId)
                .orElseThrow(() -> new RessourceIntrouvableException("Equipe", equipeId));
    }

    private Entreprise trouverEntreprise(Long entrepriseId) {
        if (entrepriseId == null) {
            throw new RessourceIntrouvableException("Entreprise", null);
        }
        return entrepriseRepository.findById(entrepriseId)
                .orElseThrow(() -> new RessourceIntrouvableException("Entreprise", entrepriseId));
    }
}
