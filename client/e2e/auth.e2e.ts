import { expect, test } from '@playwright/test';

import { PASSWORD, register, uniqueEmail } from './helpers';

test.describe('Accueil et connexion', () => {
  test("un visiteur voit la page d'accueil et peut aller vers l'inscription", async ({ page }) => {
    await page.goto('/');

    await expect(
      page.getByRole('heading', { name: 'Organise tes idées, simplement.' }),
    ).toBeVisible();
    await expect(page.locator('.feature')).toHaveCount(3);

    await page.locator('.cta-register').click();
    await expect(page).toHaveURL(/\/register$/);
    await expect(page.getByRole('heading', { name: 'Créer un compte' })).toBeVisible();
  });

  test('une page protégée renvoie un visiteur vers /login', async ({ page }) => {
    await page.goto('/notes');
    await expect(page).toHaveURL(/\/login$/);
  });

  test('inscription, déconnexion puis reconnexion', async ({ page }) => {
    const email = await register(page);

    // Connecté : l'accueil renvoie directement sur les notes
    await page.goto('/');
    await expect(page).toHaveURL(/\/notes$/);

    await page.getByRole('button', { name: 'Se déconnecter' }).click();
    await expect(page).toHaveURL(/\/login$/);

    // Après la déconnexion, le cookie est supprimé : /notes est de nouveau protégé
    await page.goto('/notes');
    await expect(page).toHaveURL(/\/login$/);

    await page.getByLabel('E-mail').fill(email);
    await page.getByLabel('Mot de passe').fill(PASSWORD);
    await page.getByRole('button', { name: 'Se connecter' }).click();
    await expect(page).toHaveURL(/\/notes$/);
    await expect(page.getByRole('heading', { name: 'Mes notes' })).toBeVisible();
  });

  test('un mauvais mot de passe affiche une erreur', async ({ page }) => {
    const email = await register(page);
    await page.getByRole('button', { name: 'Se déconnecter' }).click();

    await page.getByLabel('E-mail').fill(email);
    await page.getByLabel('Mot de passe').fill('mauvais-mot-de-passe');
    await page.getByRole('button', { name: 'Se connecter' }).click();

    await expect(page.locator('.alert-error')).toBeVisible();
    await expect(page).toHaveURL(/\/login$/);
  });

  test('on ne peut pas créer deux comptes avec le même e-mail', async ({ page }) => {
    const email = uniqueEmail();
    await register(page, email);
    await page.getByRole('button', { name: 'Se déconnecter' }).click();

    await page.goto('/register');
    await page.getByLabel('E-mail').fill(email);
    await page.getByLabel('Mot de passe').fill(PASSWORD);
    await page.getByRole('button', { name: 'Créer mon compte' }).click();

    await expect(page.locator('.alert-error')).toBeVisible();
    await expect(page).toHaveURL(/\/register$/);
  });
});
