#!/usr/bin/env node
/*
 * Preuve HTTP réelle de la concurrence sur la dernière place.
 *
 * Scénario :
 *   1. un gestionnaire authentifié crée un atelier de capacité 1 ;
 *   2. deux étudiants ouvrent chacun une session (cookie jar séparé) ;
 *   3. les deux POST /api/inscriptions partent simultanément ;
 *   4. on vérifie qu'il y a exactement un 201 et un 409, et une seule
 *      inscription CONFIRMEE côté base.
 *
 * Usage : node scripts/test-concurrence-http.mjs
 * Sortie : evidence/concurrence-http.json + résumé console.
 */
import { writeFile, mkdir } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const BASE = process.env.BASE_URL || 'http://localhost:8080';
const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const SORTIE = resolve(ROOT, 'evidence', 'concurrence-http.json');

class Client {
    constructor(nom) {
        this.nom = nom;
        this.cookies = new Map();
        this.csrf = null;
    }

    headerCookie() {
        return [...this.cookies.entries()].map(([k, v]) => `${k}=${v}`).join('; ');
    }

    capturerCookies(reponse) {
        const entetes = reponse.headers.getSetCookie?.() || [];
        for (const brut of entetes) {
            const [paire, ...attributs] = brut.split(';');
            const index = paire.indexOf('=');
            if (index < 0) continue;
            const nom = paire.slice(0, index).trim();
            const valeur = paire.slice(index + 1).trim();
            const expire = attributs.some(a => /max-age=0/i.test(a.trim()));
            if (expire || valeur === '') this.cookies.delete(nom);
            else this.cookies.set(nom, valeur);
        }
    }

    async requete(methode, chemin, corps, options = {}) {
        const entetes = { Accept: 'application/json' };
        if (this.cookies.size) entetes.Cookie = this.headerCookie();
        if (corps !== undefined) entetes['Content-Type'] = 'application/json';
        if (options.csrf && this.csrf) entetes[this.csrf.headerName] = this.csrf.token;

        const debut = performance.now();
        const reponse = await fetch(BASE + chemin, {
            method: methode,
            headers: entetes,
            body: corps === undefined ? undefined : JSON.stringify(corps),
            redirect: 'manual'
        });
        const duree = Math.round(performance.now() - debut);
        this.capturerCookies(reponse);
        const texte = await reponse.text();
        let json = null;
        try { json = texte ? JSON.parse(texte) : null; } catch { /* texte brut */ }
        return { statut: reponse.status, duree, json, texte, location: reponse.headers.get('location') };
    }

    async chargerCsrf() {
        const r = await this.requete('GET', '/api/csrf');
        if (r.statut !== 200) throw new Error(`CSRF ${this.nom} : HTTP ${r.statut} ${r.texte}`);
        this.csrf = r.json;
        return r.json;
    }

    async connecter(email, motDePasse) {
        await this.chargerCsrf();
        const r = await this.requete('POST', '/api/auth/login',
            { email, motDePasse }, { csrf: true });
        if (r.statut !== 200) throw new Error(`Connexion ${this.nom} : HTTP ${r.statut} ${r.texte}`);
        // La session est régénérée à la connexion : le jeton CSRF est rechargé.
        await this.chargerCsrf();
        this.profil = r.json;
        return r.json;
    }
}

function dateFuture(jours) {
    const d = new Date(Date.now() + jours * 86400000);
    const p = n => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T10:00:00`;
}

function resume(etape, resultat) {
    console.log(`[${etape}] HTTP ${resultat.statut} (${resultat.duree} ms)`);
}

async function main() {
    const gestionnaire = new Client('gestionnaire');
    await gestionnaire.connecter('gestionnaire@ateliercampus.tn', 'Gestionnaire2026!');
    console.log(`Gestionnaire connecté : ${gestionnaire.profil.nom}`);

    const atelier = await gestionnaire.requete('POST', '/api/ateliers', {
        titre: 'Atelier concurrence HTTP (dernière place)',
        description: "Créé par scripts/test-concurrence-http.mjs pour prouver le verrou pessimiste.",
        dateHeure: dateFuture(45),
        capacite: 1,
        animateur: 'Test automatisé',
        salle: 'Salle concurrence',
        niveau: 'Avancé'
    }, { csrf: true });
    resume('création atelier capacité 1', atelier);
    if (atelier.statut !== 201) throw new Error(`Création impossible : ${atelier.texte}`);
    const atelierId = atelier.json.id;

    const etudiants = [new Client('karim'), new Client('youssef')];
    await Promise.all([
        etudiants[0].connecter('karim@gmail.com', 'Etudiant2026!'),
        etudiants[1].connecter('youssef@gmail.com', 'Etudiant2026!')
    ]);
    console.log(`Étudiants connectés : ${etudiants.map(e => e.profil.nom).join(', ')}`);

    // Départ synchronisé : les deux fetch sont lancés dans le même tour de boucle.
    const lancement = Date.now();
    const [a, b] = await Promise.all(etudiants.map(e =>
        e.requete('POST', '/api/inscriptions', { atelierId }, { csrf: true })));
    const simultane = Date.now() - lancement;

    resume(`${etudiants[0].nom} POST /api/inscriptions`, a);
    resume(`${etudiants[1].nom} POST /api/inscriptions`, b);

    const participants = await gestionnaire.requete(
        'GET', `/api/ateliers/${atelierId}/inscriptions`, undefined);
    resume('participants (gestionnaire)', participants);

    const statuts = [a.statut, b.statut].sort((x, y) => x - y);
    const uneSeuleConfirmee = Array.isArray(participants.json)
        && participants.json.filter(i => i.statut === 'CONFIRMEE').length === 1;
    const conforme = statuts[0] === 201 && statuts[1] === 409 && uneSeuleConfirmee;

    const preuve = {
        date: new Date().toISOString(),
        baseUrl: BASE,
        scenario: 'Deux inscriptions simultanées sur un atelier de capacité 1',
        atelier: { id: atelierId, capacite: 1, titre: atelier.json.titre },
        etudiants: etudiants.map(e => e.profil.email),
        requetesSimultanees: {
            debutCommunMs: lancement,
            dureeTotaleMs: simultane,
            resultats: [
                { etudiant: etudiants[0].profil.email, statut: a.statut, dureeMs: a.duree, corps: a.json || a.texte },
                { etudiant: etudiants[1].profil.email, statut: b.statut, dureeMs: b.duree, corps: b.json || b.texte }
            ]
        },
        participants: participants.json,
        inscriptionsConfirmees: Array.isArray(participants.json)
            ? participants.json.filter(i => i.statut === 'CONFIRMEE').length : null,
        attendu: { statuts: [201, 409], inscriptionsConfirmees: 1 },
        conforme
    };

    await mkdir(dirname(SORTIE), { recursive: true });
    await writeFile(SORTIE, JSON.stringify(preuve, null, 2) + '\n', 'utf8');
    console.log(`\nPreuve écrite : ${SORTIE}`);
    console.log(`Statuts observés : ${statuts.join(' / ')} — inscriptions confirmées : ${preuve.inscriptionsConfirmees}`);
    if (!conforme) {
        console.error('ÉCHEC : le scénario concurrent ne respecte pas le contrat 201/409.');
        process.exit(1);
    }
    console.log('SUCCÈS : exactement un 201, un 409 et une seule inscription confirmée.');
}

main().catch(erreur => {
    console.error(erreur);
    process.exit(1);
});
