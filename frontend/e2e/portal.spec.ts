import { expect, test } from '@playwright/test';
import { mkdirSync } from 'node:fs';
import { resolve } from 'node:path';

const evidence = process.env.CAPTURE_DIR;
if (evidence) mkdirSync(evidence, { recursive: true });

test('inscription, détail, virement et transition depuis le portail', async ({ page }) => {
  async function capture(name: string) {
    if (evidence) await page.screenshot({ path: resolve(evidence, name), fullPage: true });
  }
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Tableau de bord' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Actualiser' })).toBeEnabled();
  await expect(page.getByRole('alert')).toHaveCount(0);
  const nav = page.getByRole('navigation');
  await nav.getByRole('button', { name: 'Bénéficiaires' }).click();
  await page.getByRole('button', { name: 'Ajouter un bénéficiaire' }).click();
  const lastName = `Démo UI ${Date.now().toString().slice(-6)}`;
  await page.getByLabel('Prénom').fill('Nadia');
  await page.getByLabel('Nom', { exact: true }).fill(lastName);
  await page.getByLabel('RIB', { exact: true }).fill('123');
  await expect(page.getByRole('button', { name: 'Enregistrer le bénéficiaire' })).toBeDisabled();
  await page.getByLabel('RIB', { exact: true }).fill('000000000000000000000033');
  await capture('25-create-beneficiary-form.png');
  await page.getByRole('button', { name: 'Enregistrer le bénéficiaire' }).click();
  const person = page.getByRole('row').filter({ hasText: lastName });
  await expect(person).toBeVisible({ timeout: 15_000 });
  await person.getByRole('button', { name: 'Voir le détail' }).click();
  await expect(page.getByRole('heading', { name: `Nadia ${lastName}` })).toBeVisible();
  await capture('23-beneficiaries-interface.png');

  await nav.getByRole('button', { name: 'Virements' }).click();
  await page.getByRole('button', { name: 'Créer un virement' }).click();
  const select = page.getByRole('combobox', { name: 'Bénéficiaire', exact: true });
  await select.selectOption({ label: `Nadia ${lastName}` });
  const beneficiaryId = await select.inputValue();
  await page.getByLabel('RIB du compte débité').fill('000000000000000000000044');
  await page.getByLabel('Montant (DH)').fill('100');
  await page.getByLabel('Description').fill('Contrôle de virement');
  await expect(page.getByRole('button', { name: 'Enregistrer le virement' })).toBeDisabled();
  await page.getByLabel('Montant (DH)').fill('12345');
  await page.getByRole('button', { name: 'Enregistrer le virement' }).click();
  await expect(page.getByRole('alert')).toHaveText('Solde du compte source insuffisant.');
  await page.getByLabel('Montant (DH)').fill('185.25');
  await capture('26-create-transfer-form.png');
  await page.getByRole('button', { name: 'Enregistrer le virement' }).click();

  const transfer = page.getByRole('row').filter({ hasText: lastName });
  await expect(transfer.getByText('En attente')).toBeVisible({ timeout: 15_000 });
  await transfer.getByRole('button', { name: 'Exécuter' }).click();
  await expect(transfer.getByText('Exécuté')).toBeVisible({ timeout: 15_000 });
  await expect(transfer.getByRole('button')).toHaveCount(0);
  await capture('24-transfers-interface.png');

  await nav.getByRole('button', { name: 'Tableau de bord' }).click();
  await expect(page.locator('.metric strong').first()).not.toHaveText('0');
  await capture('22-angular-dashboard.png');

  await nav.getByRole('button', { name: 'Assistant' }).click();
  await expect(page.getByRole('heading', { name: 'Conversation' })).toBeVisible();
  await capture('27-chatbot-interface.png');
  if (process.env.VERIFY_LLM === '1') {
    await page.getByRole('combobox', { name: 'Bénéficiaire sélectionné (facultatif)' }).selectOption(beneficiaryId);
    await page.getByLabel('Votre question').fill('Donne-moi les informations du bénéficiaire sélectionné.');
    await page.getByRole('button', { name: 'Envoyer' }).click();
    await expect(page.getByText('Consultation en cours…')).toBeVisible();
    await expect(page.getByText('Outils MCP · getBeneficiaryById')).toBeVisible({ timeout: 90_000 });
    await expect(page.locator('.bubble.assistant')).toContainText('Nadia');
    await capture('21-chatbot-conversation.png');
  }
});
