import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EntrepriseService } from '../../services/entreprise.service';
import { Entreprise } from '../../models/entreprise.model';
import { FormulaireCrud, supprimerApresConfirmation } from '../../utils/formulaire-crud';

@Component({
  selector: 'app-entreprises',
  imports: [FormsModule],
  templateUrl: './entreprises.html',
  styleUrl: './entreprises.css'
})
export class EntreprisesComponent implements OnInit {
  private readonly service = inject(EntrepriseService);

  entreprises = signal<Entreprise[]>([]);
  /** État du formulaire (affichage, mode, saisie, message d'erreur). */
  readonly form = new FormulaireCrud<Entreprise>(() => ({ nom: '', adresse: '' }));

  ngOnInit() { this.load(); }

  load() {
    this.service.getAll().subscribe(data => this.entreprises.set(data));
  }

  openAdd() { this.form.ouvrirAjout(); }

  edit(e: Entreprise) { this.form.ouvrirEdition(e); }

  save() {
    const entreprise = this.form.courant();
    this.form.enregistrer(
      enEdition => enEdition ? this.service.update(entreprise) : this.service.add(entreprise),
      () => this.load(),
    );
  }

  delete(id: number) {
    supprimerApresConfirmation('Supprimer cette entreprise ?', () => this.service.delete(id), () => this.load());
  }
}
