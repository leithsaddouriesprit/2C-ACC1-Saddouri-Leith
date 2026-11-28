import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ProjetService } from '../../services/projet.service';
import { Projet } from '../../models/projet.model';
import { messageErreur } from '../../utils/message-erreur';

@Component({
  selector: 'app-projets',
  imports: [FormsModule],
  templateUrl: './projets.html',
  styleUrl: './projets.css'
})
export class ProjetsComponent implements OnInit {
  private readonly service = inject(ProjetService);

  projets = signal<Projet[]>([]);
  showForm = signal(false);
  editMode = signal(false);
  current = signal<Projet>({ sujet: '' });
  /** Message d'échec d'enregistrement affiché dans le formulaire (null : aucun). */
  erreur = signal<string | null>(null);

  ngOnInit() { this.load(); }

  load() { this.service.getAll().subscribe(data => this.projets.set(data)); }

  openAdd() {
    this.current.set({ sujet: '' });
    this.editMode.set(false);
    this.erreur.set(null);
    this.showForm.set(true);
  }

  edit(p: Projet) {
    this.current.set({ ...p });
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
    if (confirm('Supprimer ce projet ?'))
      this.service.delete(id).subscribe(() => this.load());
  }

  cancel() {
    this.showForm.set(false);
    this.erreur.set(null);
  }

  update(field: keyof Projet, value: string) {
    this.current.update(c => ({ ...c, [field]: value }));
  }
}
