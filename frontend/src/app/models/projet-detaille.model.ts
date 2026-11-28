export interface ProjetDetaille {
  id?: number;
  description: string;
  technologie: string;
  coutProvisoire: number;
  dateDebut: string;
  // Absent : le backend conserve le lien actuel ; null : dissociation ; {id} : association.
  // En lecture, l'API renvoie { id, sujet } ou null.
  projet?: { id: number; sujet?: string } | null;
}
