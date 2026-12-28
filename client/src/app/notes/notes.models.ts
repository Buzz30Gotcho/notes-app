export type NoteStatus = 'draft' | 'active' | 'completed' | 'archived';

/** Libellés affichés à l'utilisateur (les valeurs techniques restent celles du contrat). */
export const NOTE_STATUS_LABELS: Record<NoteStatus, string> = {
  draft: 'Brouillon',
  active: 'En cours',
  completed: 'Terminée',
  archived: 'Archivée',
};

export interface NoteInput {
  title: string;
  content: string;
  date?: string | null;
  status?: NoteStatus;
  categoryId?: string | null;
}

export interface Note extends NoteInput {
  id: string;
  status: NoteStatus;
  date: string | null;
  categoryId: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface NoteFilters {
  status?: NoteStatus;
  categoryId?: string;
  from?: string;
  to?: string;
}

/** Date du jour au format AAAA-MM-JJ, en heure locale (même format que Note.date). */
export function todayIso(now: Date = new Date()): string {
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${month}-${day}`;
}

/**
 * Une note est « en retard » si elle a une date déjà passée (avant aujourd'hui)
 * et n'est pas finie (brouillon ou en cours). Les dates AAAA-MM-JJ se comparent
 * comme du texte : '2026-12-01' < '2026-12-28'.
 */
export function isOverdue(
  note: Pick<Note, 'date' | 'status'>,
  today: string = todayIso(),
): boolean {
  const unfinished = note.status === 'draft' || note.status === 'active';
  return unfinished && !!note.date && note.date < today;
}
