export interface Equipe {
  id?: number;
  nom: string;
  specialite: string;
  // Absent : en modification, le backend conserve l'entreprise actuelle ; null : dissociation ;
  // {id} : affectation. En lecture, l'API renvoie l'entreprise complète ou null.
  entreprise?: { id: number; nom?: string; adresse?: string } | null;
}
