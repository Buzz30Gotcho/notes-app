import { expect, test } from '@playwright/test';

import { register } from './helpers';

test.describe('Catégories et profil', () => {
  test.beforeEach(async ({ page }) => {
    await register(page);
  });

  test('créer une catégorie puis la donner à une note', async ({ page }) => {
    await page.getByRole('link', { name: 'Catégories' }).click();
    await page.getByLabel('Nom').fill('Sport');
    await page.getByRole('button', { name: 'Créer la catégorie' }).click();
    await expect(page.locator('.category-name', { hasText: 'Sport' })).toBeVisible();

    await page.getByRole('link', { name: 'Notes', exact: true }).click();
    await page.getByRole('button', { name: '+ Nouvelle note' }).click();
    const form = page.locator('form.create-form');
    await form.getByLabel('Titre').fill('Course à pied');
    await form.getByLabel('Catégorie').selectOption({ label: 'Sport' });
    await form.getByRole('button', { name: 'Ajouter la note' }).click();

    const note = page.locator('li.note', { hasText: 'Course à pied' });
    await expect(note.locator('.category-tag')).toHaveText('Sport');
  });

  test('modifier son nom affiché sur la page profil', async ({ page }) => {
    await page.getByRole('link', { name: 'Profil' }).click();
    await expect(page.getByText('Non renseigné')).toBeVisible();

    await page.getByRole('button', { name: 'Modifier' }).click();
    await page.getByLabel('Nom affiché').fill('Alice');
    await page.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(page.locator('dd')).toHaveText('Alice');
  });
});
