import { Component, inject, OnInit, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ProjetDetailleService } from '../../services/projet-detaille.service';
import { ProjetService } from '../../services/projet.service';
import { ProjetDetaille } from '../../models/projet-detaille.model';
import { Projet } from '../../models/projet.model';
import { FormulaireCrud, supprimerApresConfirmation } from '../../utils/formulaire-crud';

@Component({
  selector: 'app-projets-detailles',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './projets-detailles.html',
  styleUrl: './projets-detailles.css'
})
export class ProjetsDetaillesComponent implements OnInit {
  private readonly service = inject(ProjetDetailleService);
  private readonly projetService = inject(ProjetService);

  projetsDetailles = signal<ProjetDetaille[]>([]);
  projets = signal<Projet[]>([]);
  /** État du formulaire (affichage, mode, saisie, message d'erreur). */
  readonly form = new FormulaireCrud<ProjetDetaille>(
    () => ({ description: '', technologie: '', coutProvisoire: 0, dateDebut: '' })
  );
  /** Projet choisi dans le menu (lié au <select> par ngModel/ngValue). */
  selectedProjetId = signal<number | null>(null);

  ngOnInit() { this.load(); this.loadProjets(); }

  load() { this.service.getAll().subscribe(data => this.projetsDetailles.set(data)); }
  loadProjets() { this.projetService.getAll().subscribe(data => this.projets.set(data)); }

  openAdd() {
    this.selectedProjetId.set(null);
    this.form.ouvrirAjout();
  }

  edit(pd: ProjetDetaille) {
    this.selectedProjetId.set(pd.projet?.id ?? null);
    this.form.ouvrirEdition(pd);
  }

  save() {
    const payload: ProjetDetaille = {
      ...this.form.courant(),
      // null (et non undefined, que JSON.stringify supprime) : « aucun projet » est une demande explicite.
      projet: this.selectedProjetId() ? { id: this.selectedProjetId()! } : null
    };
    this.form.enregistrer(
      enEdition => enEdition ? this.service.update(payload) : this.service.add(payload),
      () => this.load(),
    );
  }

  delete(id: number) {
    supprimerApresConfirmation('Supprimer ce projet détaillé ?', () => this.service.delete(id), () => this.load());
  }
}
