import { expect, type Page } from '@playwright/test';

/** Un e-mail unique à chaque appel : chaque test a son propre compte, sans conflit. */
export function uniqueEmail(): string {
  return `e2e-${Date.now()}-${Math.random().toString(36).slice(2, 8)}@example.com`;
}

export const PASSWORD = 'motdepasse123';

/** Crée un compte via la page d'inscription ; on arrive connecté sur /notes. */
export async function register(
  page: Page,
  email = uniqueEmail(),
  displayName = '',
): Promise<string> {
  await page.goto('/register');
  if (displayName) {
    await page.getByLabel('Nom affiché').fill(displayName);
  }
  await page.getByLabel('E-mail').fill(email);
  await page.getByLabel('Mot de passe').fill(PASSWORD);
  await page.getByRole('button', { name: 'Créer mon compte' }).click();
  await expect(page).toHaveURL(/\/notes$/);
  return email;
}

/** Crée une note depuis la liste (formulaire « Nouvelle note »). */
export async function createNote(page: Page, title: string, status = 'En cours'): Promise<void> {
  await page.getByRole('button', { name: '+ Nouvelle note' }).click();
  const form = page.locator('form.create-form');
  await form.getByLabel('Titre').fill(title);
  await form.getByLabel('Statut').selectOption({ label: status });
  await form.getByRole('button', { name: 'Ajouter la note' }).click();
  await expect(page.getByRole('link', { name: title })).toBeVisible();
}
