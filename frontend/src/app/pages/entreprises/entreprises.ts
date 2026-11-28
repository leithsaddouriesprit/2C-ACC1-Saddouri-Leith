import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EntrepriseService } from '../../services/entreprise.service';
import { Entreprise } from '../../models/entreprise.model';
import { messageErreur } from '../../utils/message-erreur';

@Component({
  selector: 'app-entreprises',
  imports: [FormsModule],
  templateUrl: './entreprises.html',
  styleUrl: './entreprises.css'
})
export class EntreprisesComponent implements OnInit {
  private readonly service = inject(EntrepriseService);

  entreprises = signal<Entreprise[]>([]);
  showForm = signal(false);
  editMode = signal(false);
  current = signal<Entreprise>({ nom: '', adresse: '' });
  /** Message d'échec d'enregistrement affiché dans le formulaire (null : aucun). */
  erreur = signal<string | null>(null);

  ngOnInit() { this.load(); }

  load() {
    this.service.getAll().subscribe(data => this.entreprises.set(data));
  }

  openAdd() {
    this.current.set({ nom: '', adresse: '' });
    this.editMode.set(false);
    this.erreur.set(null);
    this.showForm.set(true);
  }

  edit(e: Entreprise) {
    this.current.set({ ...e });
    this.editMode.set(true);
    this.erreur.set(null);
    this.showForm.set(true);
  }

  save() {
    this.erreur.set(null); // nouvelle tentative : l'ancien message disparaît
    const obs = this.editMode()
      ? this.service.update(this.current())
      : this.service.add(this.current());
    obs.subscribe({
      next: () => { this.load(); this.cancel(); },
      // Échec : formulaire et saisie conservés, liste non rechargée, message affiché.
      error: (err: unknown) => this.erreur.set(messageErreur(err)),
    });
  }

  delete(id: number) {
    if (confirm('Supprimer cette entreprise ?'))
      this.service.delete(id).subscribe(() => this.load());
  }

  cancel() {
    this.showForm.set(false);
    this.erreur.set(null);
  }

  update(field: keyof Entreprise, value: string) {
    this.current.update(c => ({ ...c, [field]: value }));
  }
}
