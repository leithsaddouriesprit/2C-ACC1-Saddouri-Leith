import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EquipeService } from '../../services/equipe.service';
import { EntrepriseService } from '../../services/entreprise.service';
import { Equipe } from '../../models/equipe.model';
import { Entreprise } from '../../models/entreprise.model';
import { FormulaireCrud, supprimerApresConfirmation } from '../../utils/formulaire-crud';

@Component({
  selector: 'app-equipes',
  imports: [FormsModule],
  templateUrl: './equipes.html',
  styleUrl: './equipes.css'
})
export class EquipesComponent implements OnInit {
  private readonly service = inject(EquipeService);
  private readonly entrepriseService = inject(EntrepriseService);

  equipes = signal<Equipe[]>([]);
  entreprises = signal<Entreprise[]>([]);
  /** État du formulaire (affichage, mode, saisie, message d'erreur). */
  readonly form = new FormulaireCrud<Equipe>(() => ({ nom: '', specialite: '' }));
  /** Entreprise choisie dans le menu (liée au <select> par ngModel/ngValue). */
  selectedEntrepriseId = signal<number | null>(null);

  ngOnInit() { this.load(); this.loadEntreprises(); }

  load() { this.service.getAll().subscribe(data => this.equipes.set(data)); }
  loadEntreprises() { this.entrepriseService.getAll().subscribe(data => this.entreprises.set(data)); }

  openAdd() {
    this.selectedEntrepriseId.set(null);
    this.form.ouvrirAjout();
  }

  edit(e: Equipe) {
    this.selectedEntrepriseId.set(e.entreprise?.id ?? null);
    this.form.ouvrirEdition(e);
  }

  save() {
    const payload: Equipe = {
      ...this.form.courant(),
      // null (et non undefined, que JSON.stringify supprime) : « aucune entreprise » est une demande explicite.
      entreprise: this.selectedEntrepriseId() ? { id: this.selectedEntrepriseId()! } : null
    };
    this.form.enregistrer(
      enEdition => enEdition ? this.service.update(payload) : this.service.add(payload),
      () => this.load(),
    );
  }

  delete(id: number) {
    supprimerApresConfirmation('Supprimer cette équipe ?', () => this.service.delete(id), () => this.load());
  }
}
