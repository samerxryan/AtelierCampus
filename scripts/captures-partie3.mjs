#!/usr/bin/env node
/*
 * Captures réelles de l'application AtelierCampus Partie 3.
 * Navigateur : Google Chrome piloté par playwright-core, contre l'application
 * Spring Boot réellement démarrée sur http://localhost:8080.
 *
 * Usage : node scripts/captures-partie3.mjs
 */
import { chromium } from 'playwright-core';
import { mkdir, writeFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const BASE = process.env.BASE_URL || 'http://localhost:8080';
const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const OUT = resolve(ROOT, 'documentation', 'screenshots', 'partie3');
const CHROME = process.env.CHROME_PATH
    || 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';

const journal = [];

function noter(fichier, description) {
    journal.push({ fichier, description, date: new Date().toISOString() });
    console.log(`  ✓ ${fichier} — ${description}`);
}

async function nouvelOnglet(browser) {
    const context = await browser.newContext({
        viewport: { width: 1440, height: 1000 },
        locale: 'fr-FR',
        timezoneId: 'Europe/Paris',
        deviceScaleFactor: 1
    });
    const page = await context.newPage();
    page.on('dialog', dialogue => dialogue.accept());
    return { context, page };
}

async function caption(page, chemin, description, options = {}) {
    await page.screenshot({ path: resolve(OUT, chemin), animations: 'disabled', ...options });
    noter(chemin, description);
}

async function element(locator, chemin, description) {
    await locator.screenshot({ path: resolve(OUT, chemin), animations: 'disabled' });
    noter(chemin, description);
}

async function attendreToast(page, texte) {
    await page.locator('#toast').filter({ hasText: texte }).waitFor({ timeout: 15000 });
}

async function attendreToastDisparu(page) {
    await page.waitForFunction(
        () => document.querySelector('#toast').classList.contains('hidden'),
        null, { timeout: 10000 });
}

async function connexion(page, email, motDePasse) {
    await page.locator('#loginEmail').fill(email);
    await page.locator('#loginPassword').fill(motDePasse);
    await page.locator('#loginForm').getByRole('button', { name: 'Se connecter' }).click();
    await page.locator('#profilePanel:not(.hidden)').waitFor({ timeout: 15000 });
}

async function executerVerification(page, nom) {
    const avant = await page.locator('#results .result').count();
    await page.locator(`[data-test="${nom}"]`).click();
    await page.locator('#results .result').nth(avant).waitFor({ timeout: 30000 });
    await page.waitForFunction(
        n => document.querySelectorAll('#results .result').length > n,
        avant,
        { timeout: 30000 });
}

async function main() {
    await mkdir(OUT, { recursive: true });
    const browser = await chromium.launch({ executablePath: CHROME, headless: true });

    try {
        /* ---------------- 1. Catalogue public ---------------- */
        {
            const { context, page } = await nouvelOnglet(browser);
            await page.goto(BASE + '/', { waitUntil: 'load' });
            await page.locator('#workshops article').first().waitFor({ timeout: 20000 });
            await page.locator('#workshops article').first().getByText('Sécurité Web').waitFor();
            await caption(page, '01_accueil_catalogue_public.png',
                'Accueil public et catalogue des ateliers futurs disponibles', { fullPage: true });

            await page.locator('#search').fill('OWASP');
            await page.locator('#searchForm').getByRole('button', { name: 'Rechercher' }).click();
            await page.waitForFunction(() =>
                document.querySelectorAll('#workshops article').length === 1);
            await element(page.locator('#catalogue'), '02_recherche_OWASP.png',
                'Recherche JPQL paramétrée « OWASP » : un seul atelier retourné');

            await page.locator('#search').fill('');
            await page.locator('#searchForm').getByRole('button', { name: 'Rechercher' }).click();
            await page.waitForFunction(() =>
                document.querySelectorAll('#workshops article').length === 2);
            await page.locator('#workshops article').first().getByRole('button', { name: 'Détails' }).click();
            await page.locator('#modal:not(.hidden)').waitFor();
            await element(page.locator('#modal .modal-dialog'), '03_detail_atelier.png',
                'Détail d’un atelier : capacité, confirmés et places restantes');
            await context.close();
        }

        /* ---------------- 2. Connexion étudiant ---------------- */
        {
            const { context, page } = await nouvelOnglet(browser);
            await page.goto(BASE + '/', { waitUntil: 'load' });
            await page.locator('#workshops article').first().waitFor();
            await page.locator('#loginEmail').fill('karim@gmail.com');
            await page.locator('#loginPassword').fill('Etudiant2026!');
            await page.locator('#espace').scrollIntoViewIfNeeded();
            await element(page.locator('#espace'), '04_connexion_etudiant.png',
                'Formulaire de connexion étudiant (session, BCrypt, CSRF)');

            await page.locator('#loginForm').getByRole('button', { name: 'Se connecter' }).click();
            await page.locator('#profilePanel:not(.hidden)').waitFor({ timeout: 15000 });
            await page.locator('#mineBody tr').first().waitFor({ timeout: 15000 });
            await attendreToastDisparu(page);
            await element(page.locator('#espace'), '05_espace_etudiant.png',
                'Espace étudiant authentifié : inscription confirmée existante');

            await page.locator('#catalogue').scrollIntoViewIfNeeded();
            await page.locator('#workshops article').first().getByRole('button', { name: "S'inscrire" }).click();
            await attendreToast(page, 'Inscription confirmée');
            await caption(page, '06_inscription_confirmee.png',
                'Inscription confirmée : toast de succès et place réservée');

            await page.locator('#espace').scrollIntoViewIfNeeded();
            await page.waitForFunction(() =>
                document.querySelectorAll('#mineBody tr').length === 2, null, { timeout: 15000 });
            await attendreToastDisparu(page);
            await element(page.locator('#espace'), '07_mes_inscriptions_confirmee.png',
                'Mes inscriptions : deux lignes CONFIRMÉE et action Annuler');

            const ligneWeb = page.locator('#mineBody tr', { hasText: 'Sécurité Web' });
            await ligneWeb.getByRole('button', { name: 'Annuler' }).click();
            await attendreToast(page, 'Inscription annulée');
            await ligneWeb.getByText('Annulée').waitFor({ timeout: 15000 });
            await attendreToastDisparu(page);
            await element(page.locator('#espace'), '08_annulation.png',
                'Annulation : la place est restituée, le statut passe à ANNULÉE');

            await ligneWeb.getByRole('button', { name: 'Réactiver' }).click();
            await attendreToast(page, 'Inscription réactivée');
            await ligneWeb.getByText('Confirmée').waitFor({ timeout: 15000 });
            await attendreToastDisparu(page);
            await element(page.locator('#espace'), '09_reactivation.png',
                'Réactivation : même enregistrement réutilisé, statut CONFIRMÉE');
            await context.close();
        }

        /* ---------------- 3. Gestionnaire ---------------- */
        {
            const { context, page } = await nouvelOnglet(browser);
            await page.goto(BASE + '/', { waitUntil: 'load' });
            await page.locator('#workshops article').first().waitFor();
            await connexion(page, 'gestionnaire@ateliercampus.tn', 'Gestionnaire2026!');
            await page.locator('#gestion:not(.hidden)').waitFor();
            await page.locator('#managerBody tr').first().waitFor({ timeout: 15000 });
            await attendreToastDisparu(page);
            await element(page.locator('#gestion'), '10_gestionnaire_tableau_de_bord.png',
                'Tableau de bord gestionnaire : indicateurs et les quatre ateliers');

            await page.locator('#newAtelier').click();
            await page.locator('#formPanel:not(.hidden)').waitFor();
            await page.locator('#atelierTitre').fill('Atelier capture — sensibilisation');
            await page.locator('#atelierDescription').fill(
                'Atelier créé depuis l’interface gestionnaire pendant la campagne de captures.');
            const futur = new Date(Date.now() + 12 * 86400000);
            const iso = new Date(futur.getTime() - futur.getTimezoneOffset() * 60000)
                .toISOString().slice(0, 16);
            await page.locator('#atelierDate').fill(iso);
            await page.locator('#atelierCapacite').fill('8');
            await page.locator('#atelierAnimateur').fill('Équipe pédagogique');
            await page.locator('#atelierSalle').fill('Salle E');
            await page.locator('#atelierNiveau').fill('Débutant');
            await element(page.locator('#formPanel'), '11_gestionnaire_formulaire.png',
                'Formulaire de création d’un atelier (validation côté client et serveur)');

            await page.locator('#atelierForm').getByRole('button', { name: "Enregistrer l'atelier" }).click();
            await attendreToast(page, 'Atelier créé');
            await page.locator('#managerBody').getByText('Atelier capture — sensibilisation').waitFor();
            await attendreToastDisparu(page);
            await element(page.locator('#gestion'), '12_gestionnaire_atelier_cree.png',
                'Atelier créé et visible immédiatement dans le tableau de bord');

            const ligneCrypto = page.locator('#managerBody tr', { hasText: 'Cryptographie Appliquée' });
            await ligneCrypto.getByRole('button', { name: 'Participants' }).click();
            await page.locator('#modal:not(.hidden)').waitFor();
            await element(page.locator('#modal .modal-dialog'), '13_gestionnaire_participants.png',
                'Participants d’un atelier avec statut de chaque inscription');

            await page.locator('#modalClose').click();
            const ligneCapture = page.locator('#managerBody tr', { hasText: 'Atelier capture — sensibilisation' });
            await ligneCapture.getByRole('button', { name: 'Supprimer' }).click();
            await attendreToast(page, 'Atelier supprimé');
            await page.waitForFunction(() =>
                !document.querySelector('#managerBody').innerText.includes('Atelier capture'));
            await context.close();
        }

        /* ---------------- 4. Vérifications HTTP ---------------- */
        {
            const { context, page } = await nouvelOnglet(browser);
            await page.goto(BASE + '/verification.html', { waitUntil: 'load' });
            await page.locator('[data-test="catalogue"]').waitFor();
            // La barre de navigation est sticky : on la fixe pour que la capture
            // d'un bloc de résultats ne soit pas recouverte par l'en-tête.
            await page.evaluate(() => {
                document.querySelector('.topbar').style.position = 'static';
            });

            for (const test of ['unauth', 'notfound', 'invalid', 'role']) {
                await executerVerification(page, test);
            }
            await element(page.locator('#results'), '14_api_400_401_403_404.png',
                'Statuts réels 400, 401, 403 et 404 observés sur l’API');

            await page.locator('#clearResults').click();
            for (const test of ['csrf', 'ownership', 'full', 'register']) {
                await executerVerification(page, test);
            }
            await element(page.locator('#results'), '15_api_csrf_ownership_409.png',
                'CSRF absent, propriété d’une inscription et atelier complet : 403/409');

            await page.locator('#clearResults').click();
            await executerVerification(page, 'concurrency');
            await element(page.locator('#results'), '16_concurrence_http.png',
                'Preuve HTTP réelle : deux inscriptions simultanées, un 201 et un 409');

            await context.close();
        }

        /* ---------------- 5. Réponses JSON brutes ---------------- */
        {
            const { context, page } = await nouvelOnglet(browser);
            await page.goto(BASE + '/api/mes-inscriptions', { waitUntil: 'load' });
            await page.locator('body').waitFor();
            await caption(page, '17_api_401_json.png',
                'Réponse JSON 401 sur /api/mes-inscriptions sans session');

            await page.goto(BASE + '/api/ateliers/99999', { waitUntil: 'load' });
            await caption(page, '18_api_404_json.png',
                'Réponse JSON 404 sur un atelier inexistant');
            await context.close();
        }
    } finally {
        await browser.close();
    }

    await writeFile(resolve(OUT, 'JOURNAL_CAPTURES.json'),
        JSON.stringify({ baseUrl: BASE, navigateur: 'Google Chrome (headless) via playwright-core', captures: journal }, null, 2) + '\n',
        'utf8');
    console.log(`\n${journal.length} captures réelles écrites dans ${OUT}`);
}

main().catch(erreur => {
    console.error(erreur);
    process.exit(1);
});
