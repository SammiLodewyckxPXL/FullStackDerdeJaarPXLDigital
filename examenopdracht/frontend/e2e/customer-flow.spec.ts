import { expect, test } from './coverage-fixture';

test('anonymous bezoeker wordt naar login gestuurd', async ({ coveragePage: page }) => {
  await page.goto('/orders');

  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole('heading', { name: 'Kies je demo-profiel' })).toBeVisible();
});

test('klant bekijkt het weekmenu, plaatst een bestelling en annuleert ze', async ({
  coveragePage: page,
}) => {
  await page.goto('/');
  await expect(page).toHaveURL(/\/login$/);

  await page.getByRole('button', { name: 'Inloggen als Jamie Vermeulen' }).click();
  await expect(page).toHaveURL(/\/welcome$/);
  await expect(page.getByRole('heading', { name: /Welkom terug/ })).toBeVisible();

  await page.getByRole('link', { name: 'Weekmenu', exact: true }).click();
  await expect(page.getByRole('heading', { name: /Wat eten we/ })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Pasta pesto' })).toBeVisible();
  await page.getByRole('button', { name: 'Selecteer recept: Pasta pesto' }).click();
  await expect(page.locator('.selection-bar')).toContainText('geselecteerd');

  await page.getByRole('button', { name: /Bestel geselecteerd/ }).click();
  await expect(page).toHaveURL(/\/checkout$/);
  await expect(page.getByRole('heading', { name: 'Stel je box samen' })).toBeVisible();
  await expect(page.locator('.slot').first()).toBeVisible();

  await page.getByLabel('Naam ontvanger').fill('Jamie Vermeulen');
  await page.getByLabel('Straat').fill('Stationsstraat');
  await page.getByLabel('Huisnummer').fill('10');
  await page.getByLabel('Stad').fill('Hasselt');

  await page.getByRole('button', { name: /Bestelling plaatsen/ }).click();
  await expect(page).toHaveURL(/\/orders\/[0-9a-f-]+$/);
  await expect(page.locator('.detail-card .badge')).toHaveText('CONFIRMED');

  await page.getByRole('button', { name: 'Annuleer bestelling' }).click();
  await expect(page.locator('.detail-card .badge')).toHaveText('CANCELLED');

  await page.getByRole('link', { name: /Terug naar welkom/ }).click();
  await expect(page).toHaveURL(/\/welcome$/);
});

test('klant kan vanuit de welkompagina naar alle bestellingen', async ({
  coveragePage: page,
}) => {
  await page.goto('/login');
  await page.getByRole('button', { name: 'Inloggen als Jamie Vermeulen' }).click();

  await page.getByRole('link', { name: /Bekijk bestellingen/ }).click();
  await expect(page).toHaveURL(/\/orders$/);
  await expect(page.getByRole('heading', { name: 'Mijn bestellingen' })).toBeVisible();
  await expect(page.locator('.order-card').first()).toBeVisible();
});
