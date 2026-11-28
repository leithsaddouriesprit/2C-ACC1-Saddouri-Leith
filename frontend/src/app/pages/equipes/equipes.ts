import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EquipeService } from '../../services/equipe.service';
import { EntrepriseService } from '../../services/entreprise.service';
import { Equipe } from '../../models/equipe.model';
import { Entreprise } from '../../models/entreprise.model';
import { messageErreur } from '../../utils/message-erreur';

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
  showForm = signal(false);
  editMode = signal(false);
  current = signal<Equipe>({ nom: '', specialite: '' });
  selectedEntrepriseId = signal<number | null>(null);
  /** Message d'échec d'enregistrement affiché dans le formulaire (null : aucun). */
  erreur = signal<string | null>(null);

  ngOnInit() { this.load(); this.loadEntreprises(); }

  load() { this.service.getAll().subscribe(data => this.equipes.set(data)); }
  loadEntreprises() { this.entrepriseService.getAll().subscribe(data => this.entreprises.set(data)); }

  openAdd() {
    this.current.set({ nom: '', specialite: '' });
    this.selectedEntrepriseId.set(null);
    this.editMode.set(false);
    this.erreur.set(null);
    this.showForm.set(true);
  }

  edit(e: Equipe) {
    this.current.set({ ...e });
    this.selectedEntrepriseId.set(e.entreprise?.id ?? null);
    this.editMode.set(true);
    this.erreur.set(null);
    this.showForm.set(true);
  }

  save() {
    this.erreur.set(null); // nouvelle tentative : l'ancien message disparaît
    const payload: Equipe = {
      ...this.current(),
      // null (et non undefined, que JSON.stringify supprime) : « aucune entreprise » est une demande explicite.
      entreprise: this.selectedEntrepriseId() ? { id: this.selectedEntrepriseId()! } : null
    };
    const obs = this.editMode()
      ? this.service.update(payload)
      : this.service.add(payload);
    obs.subscribe({
      next: () => { this.load(); this.cancel(); },
      // Échec : formulaire et saisie conservés, liste non rechargée, message affiché.
      error: (err: unknown) => this.erreur.set(messageErreur(err)),
    });
  }

  delete(id: number) {
    if (confirm('Supprimer cette équipe ?'))
      this.service.delete(id).subscribe(() => this.load());
  }

  cancel() {
    this.showForm.set(false);
    this.erreur.set(null);
  }

  update(field: keyof Equipe, value: string) {
    this.current.update(c => ({ ...c, [field]: value }));
  }
}
