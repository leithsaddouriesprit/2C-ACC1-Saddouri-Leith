package tn.esprit.backend.controller;

import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backend.dto.ProjetDetailleRequest;
import tn.esprit.backend.dto.ProjetDetailleResponse;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.service.IProjetDetailleService;

import java.util.List;

@RestController
@RequestMapping("/projet-detaille")
@AllArgsConstructor
@CrossOrigin("*")
public class ProjetDetailleController {

    IProjetDetailleService projetDetailleService;

    @PostMapping("/add")
    public ProjetDetailleResponse addProjetDetaille(@RequestBody ProjetDetailleRequest request) {
        return ProjetDetailleResponse.from(projetDetailleService.addProjetDetaille(request));
    }

    @PutMapping("/update")
    public ProjetDetailleResponse updateProjetDetaille(@RequestBody ProjetDetailleRequest request) {
        return ProjetDetailleResponse.from(projetDetailleService.updateProjetDetaille(request));
    }

    @DeleteMapping("/delete/{id}")
    public void deleteProjetDetaille(@PathVariable Long id) {
        projetDetailleService.deleteProjetDetaille(id);
    }

    @GetMapping("/get/{id}")
    public ProjetDetailleResponse getProjetDetailleById(@PathVariable Long id) {
        return ProjetDetailleResponse.from(projetDetailleService.getProjetDetailleById(id));
    }

    @GetMapping("/all")
    public List<ProjetDetailleResponse> getAllProjetsDetailles() {
        return toResponses(projetDetailleService.getAllProjetsDetailles());
    }

    @GetMapping("/by-projet/{projetId}")
    public List<ProjetDetailleResponse> getProjetDetaillesByProjet(@PathVariable Long projetId) {
        return toResponses(projetDetailleService.getProjetDetaillesByProjet(projetId));
    }

    @PutMapping("/assign-projet/{projetDetailleId}/{projetId}")
    public ProjetDetailleResponse assignProjetDetailleToProjet(@PathVariable Long projetDetailleId, @PathVariable Long projetId) {
        return ProjetDetailleResponse.from(projetDetailleService.assignProjetDetailleToProjet(projetDetailleId, projetId));
    }

    private static List<ProjetDetailleResponse> toResponses(List<ProjetDetaille> details) {
        return details.stream().map(ProjetDetailleResponse::from).toList();
    }
}
