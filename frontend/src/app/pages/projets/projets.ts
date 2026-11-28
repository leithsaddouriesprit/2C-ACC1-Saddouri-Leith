import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ProjetService } from '../../services/projet.service';
import { Projet } from '../../models/projet.model';
import { FormulaireCrud, supprimerApresConfirmation } from '../../utils/formulaire-crud';

@Component({
  selector: 'app-projets',
  imports: [FormsModule],
  templateUrl: './projets.html',
  styleUrl: './projets.css'
})
export class ProjetsComponent implements OnInit {
  private readonly service = inject(ProjetService);

  projets = signal<Projet[]>([]);
  /** État du formulaire (affichage, mode, saisie, message d'erreur). */
  readonly form = new FormulaireCrud<Projet>(() => ({ sujet: '' }));

  ngOnInit() { this.load(); }

  load() { this.service.getAll().subscribe(data => this.projets.set(data)); }

  openAdd() { this.form.ouvrirAjout(); }

  edit(p: Projet) { this.form.ouvrirEdition(p); }

  save() {
    const projet = this.form.courant();
    this.form.enregistrer(
      enEdition => enEdition ? this.service.update(projet) : this.service.add(projet),
      () => this.load(),
    );
  }

  delete(id: number) {
    supprimerApresConfirmation('Supprimer ce projet ?', () => this.service.delete(id), () => this.load());
  }
}
