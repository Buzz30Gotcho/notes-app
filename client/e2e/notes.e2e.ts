import { expect, test } from '@playwright/test';

import { createNote, register } from './helpers';

test.describe('Notes', () => {
  test.beforeEach(async ({ page }) => {
    await register(page);
  });

  test('créer une note : elle apparaît dans la liste avec son statut', async ({ page }) => {
    await createNote(page, 'Acheter du pain', 'Brouillon');

    const note = page.locator('li.note', { hasText: 'Acheter du pain' });
    await expect(note.locator('.badge')).toHaveText('Brouillon');
    await expect(page.locator('.subtitle')).toHaveText('1 note');
  });

  test('cocher une note la passe en « Terminée »', async ({ page }) => {
    await createNote(page, 'Faire du sport');
    const note = page.locator('li.note', { hasText: 'Faire du sport' });

    await note.getByRole('checkbox').check();

    await expect(note.locator('.badge')).toHaveText('Terminée');
  });

  test('ouvrir une note, la modifier puis revenir à la liste', async ({ page }) => {
    await createNote(page, 'Réviser Angular');

    await page.getByRole('link', { name: 'Réviser Angular' }).click();
    await expect(page.getByRole('heading', { name: 'Réviser Angular' })).toBeVisible();

    await page.getByRole('button', { name: 'Modifier' }).click();
    const form = page.locator('form.edit-form');
    await form.getByLabel('Titre').fill('Réviser Angular et Spring');
    await form.getByLabel('Statut').selectOption({ label: 'Archivée' });
    await form.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(page.getByText('Modifications enregistrées.')).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Réviser Angular et Spring' })).toBeVisible();

    await page.getByRole('link', { name: '← Retour aux notes' }).click();
    const note = page.locator('li.note', { hasText: 'Réviser Angular et Spring' });
    await expect(note.locator('.badge')).toHaveText('Archivée');
  });

  test('supprimer une note après confirmation', async ({ page }) => {
    await createNote(page, 'Note à jeter');

    // La fenêtre « Supprimer la note … ? » est acceptée automatiquement
    page.once('dialog', (dialog) => dialog.accept());
    await page.getByRole('button', { name: 'Supprimer « Note à jeter »' }).click();

    await expect(page.getByText('Aucune note pour le moment.')).toBeVisible();
  });

  test('filtrer par statut', async ({ page }) => {
    await createNote(page, 'Idée en brouillon', 'Brouillon');
    await createNote(page, 'Tâche en cours', 'En cours');

    await page
      .getByRole('form', { name: 'Filtres' })
      .getByLabel('Statut')
      .selectOption({ label: 'Brouillon' });

    await expect(page.getByRole('link', { name: 'Idée en brouillon' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Tâche en cours' })).toHaveCount(0);
  });

  test('une note non finie à date passée a le badge « En retard »', async ({ page }) => {
    await page.getByRole('button', { name: '+ Nouvelle note' }).click();
    const form = page.locator('form.create-form');
    await form.getByLabel('Titre').fill('Rendre le projet');
    await form.getByLabel('Date').fill('2020-01-15');
    await form.getByRole('button', { name: 'Ajouter la note' }).click();

    const note = page.locator('li.note', { hasText: 'Rendre le projet' });
    await expect(note.locator('.status-overdue')).toHaveText('En retard');
  });
});
