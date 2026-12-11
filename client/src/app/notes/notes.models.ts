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