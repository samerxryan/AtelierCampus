/* AtelierCampus — démonstrateur Partie 3 (Fetch API + sessions + CSRF) */
'use strict';

const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

let csrfToken = '';
let session = null;          // { email, nom, role }
let managerData = [];        // ateliers pour l'édition
let toastTimer = null;

class ApiError extends Error {
    constructor(status, message, details) {
        super(message);
        this.status = status;
        this.details = details;
    }
}

/* ------------------------------------------------------------------ */
/* Utilitaires                                                         */
/* ------------------------------------------------------------------ */
function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = text;
    return node;
}

function btn(label, className, onClick, options = {}) {
    const node = el('button', `btn ${className}`.trim(), label);
    node.type = 'button';
    if (options.disabled) node.disabled = true;
    if (options.title) node.title = options.title;
    if (onClick) node.addEventListener('click', onClick);
    return node;
}

function badge(text, variant) {
    return el('span', `badge ${variant || 'badge-neutral'}`, text);
}

function formatDate(value, short = false) {
    if (!value) return '—';
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return value;
    return date.toLocaleString('fr-FR', short
        ? { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' }
        : { dateStyle: 'long', timeStyle: 'short' });
}

function future(value) {
    const date = new Date(value);
    return !Number.isNaN(date.getTime()) && date.getTime() > Date.now();
}

function toast(message, type = 'success') {
    const node = $('#toast');
    node.textContent = message;
    node.className = `toast ${type}`;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => node.classList.add('hidden'), 4800);
}

function showError(node, message) {
    node.textContent = message;
    node.classList.remove('hidden');
}

function hideError(node) {
    node.textContent = '';
    node.classList.add('hidden');
}

function openModal(title, content) {
    $('#modalTitle').textContent = title;
    $('#modalBody').replaceChildren(content);
    $('#modal').classList.remove('hidden');
    document.body.style.overflow = 'hidden';
}

function closeModal() {
    $('#modal').classList.add('hidden');
    $('#modalBody').replaceChildren();
    document.body.style.overflow = '';
}

/* ------------------------------------------------------------------ */
/* Client HTTP                                                         */
/* ------------------------------------------------------------------ */
async function refreshCsrf() {
    const response = await fetch('/api/csrf', { credentials: 'same-origin' });
    if (!response.ok) throw new ApiError(response.status, 'Impossible d\'obtenir le jeton CSRF');
    const data = await response.json();
    csrfToken = data.token;
    return csrfToken;
}

async function api(path, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = { ...(options.headers || {}) };
    const init = { method, credentials: 'same-origin', headers };

    if (options.body !== undefined) {
        headers['Content-Type'] = 'application/json';
        init.body = JSON.stringify(options.body);
    }
    if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
        if (!csrfToken) await refreshCsrf();
        headers['X-CSRF-TOKEN'] = csrfToken;
    }

    const response = await fetch('/api' + path, init);
    const text = await response.text();
    let data = null;
    if (text) {
        try { data = JSON.parse(text); } catch { data = text; }
    }

    if (!response.ok) {
        const message = (data && (data.message || data.error || data.erreur))
            || `Erreur HTTP ${response.status}`;
        if (response.status === 401) {
            session = null;
            renderSession();
        }
        throw new ApiError(response.status, message, data && data.details);
    }
    return data;
}

/* ------------------------------------------------------------------ */
/* Rendu de session                                                    */
/* ------------------------------------------------------------------ */
function roleLabel(role) {
    return role === 'GESTIONNAIRE' ? 'Gestionnaire' : 'Étudiant';
}

function renderSession() {
    const badgeNode = $('#sessionBadge');
    const logoutNode = $('#logout');
    const navGestion = $('#navGestion');

    if (session) {
        badgeNode.textContent = `${session.nom} · ${roleLabel(session.role)}`;
        badgeNode.classList.remove('hidden');
        logoutNode.classList.remove('hidden');
        $('#loginPanel').classList.add('hidden');
        $('#profilePanel').classList.remove('hidden');
        $('#profileName').textContent = session.nom;
        $('#profileEmail').textContent = session.email;
        $('#profileRole').textContent = roleLabel(session.role);

        if (session.role === 'GESTIONNAIRE') {
            navGestion.classList.remove('hidden');
            $('#studentSpace').classList.add('hidden');
            $('#gestion').classList.remove('hidden');
            loadManager().catch(handleError);
        } else {
            navGestion.classList.add('hidden');
            $('#studentSpace').classList.remove('hidden');
            $('#gestion').classList.add('hidden');
            loadMine().catch(handleError);
        }
    } else {
        badgeNode.classList.add('hidden');
        logoutNode.classList.add('hidden');
        navGestion.classList.add('hidden');
        $('#loginPanel').classList.remove('hidden');
        $('#profilePanel').classList.add('hidden');
        $('#gestion').classList.add('hidden');
        $('#studentSpace').classList.remove('hidden');
        $('#mineBody').replaceChildren();
        $('#mineEmpty').classList.add('hidden');
    }
}

function handleError(error) {
    if (error instanceof ApiError) {
        toast(error.message, 'error');
    } else {
        toast('Erreur inattendue : ' + error.message, 'error');
    }
}

/* ------------------------------------------------------------------ */
/* Catalogue public                                                    */
/* ------------------------------------------------------------------ */
function statutAtelier(atelier) {
    if (atelier.commence) return badge('Terminé', 'badge-neutral');
    if (atelier.complet) return badge('Complet', 'badge-danger');
    return badge(`${atelier.placesDisponibles} place(s)`, 'badge-ok');
}

function atelierCard(atelier) {
    const card = el('article', 'card');

    const top = el('div', 'card-top');
    top.append(el('h3', null, atelier.titre), statutAtelier(atelier));

    const description = el('p', 'card-desc', atelier.description || '');
    if (description.textContent.length > 150) {
        description.textContent = description.textContent.slice(0, 147) + '…';
    }

    const meta = el('div', 'card-meta');
    meta.append(
        el('span', null, `📅 ${formatDate(atelier.dateHeure)}`),
        el('span', null, `Capacité : ${atelier.inscriptionsConfirmees} / ${atelier.capacite} confirmés · ${atelier.placesDisponibles} place(s) restante(s)`)
    );

    const actions = el('div', 'card-actions');
    actions.append(btn('Détails', 'btn-ghost', () => showDetail(atelier.id)));

    const inscription = btn(
        atelier.complet ? 'Complet' : (atelier.commence ? 'Terminé' : 'S\'inscrire'),
        '',
        () => {
            if (!session) {
                toast('Connectez-vous pour vous inscrire.', 'error');
                $('#loginEmail').focus();
                $('#espace').scrollIntoView({ behavior: 'smooth' });
                return;
            }
            if (session.role !== 'ETUDIANT') {
                toast('Seul un étudiant peut s\'inscrire à un atelier.', 'error');
                return;
            }
            inscrire(atelier.id);
        },
        { disabled: atelier.complet || atelier.commence }
    );

    actions.append(inscription);
    card.append(top, description, meta, actions);
    return card;
}

async function loadCatalogue() {
    const recherche = $('#search').value.trim();
    const ateliers = await api('/ateliers' + (recherche ? '?q=' + encodeURIComponent(recherche) : ''));
    const container = $('#workshops');
    container.replaceChildren();

    if (!Array.isArray(ateliers) || ateliers.length === 0) {
        container.append(el('p', 'empty', 'Aucun atelier futur disponible ne correspond à cette recherche.'));
        return;
    }
    ateliers.forEach(atelier => container.append(atelierCard(atelier)));
}

/* ------------------------------------------------------------------ */
/* Détail d'un atelier                                                 */
/* ------------------------------------------------------------------ */
async function showDetail(id) {
    try {
        const atelier = await api(`/ateliers/${id}`);
        const content = el('div');

        content.append(el('p', null, atelier.description || ''));

        const grid = el('div', 'detail-grid');
        const ajouter = (label, value) => {
            const item = el('div', 'detail-item');
            item.append(el('span', null, label), el('strong', null, String(value)));
            grid.append(item);
        };
        ajouter('Date', formatDate(atelier.dateHeure));
        ajouter('Capacité', atelier.capacite);
        ajouter('Inscriptions confirmées', atelier.inscriptionsConfirmees);
        ajouter('Places restantes', atelier.placesDisponibles);
        ajouter('Animateur', atelier.animateur || '—');
        ajouter('Salle', atelier.salle || '—');
        ajouter('Niveau', atelier.niveau || '—');
        ajouter('État', atelier.commence ? 'Atelier commencé' : (atelier.complet ? 'Complet' : 'Disponible'));
        content.append(grid);

        const actions = el('div', 'card-actions');
        if (session && session.role === 'ETUDIANT' && !atelier.complet && !atelier.commence) {
            actions.append(btn('Confirmer mon inscription', '', async () => {
                await inscrire(atelier.id);
                closeModal();
            }));
        } else if (!session) {
            actions.append(btn('Se connecter pour s\'inscrire', 'btn-ghost', () => {
                closeModal();
                $('#espace').scrollIntoView({ behavior: 'smooth' });
                $('#loginEmail').focus();
            }));
        }
        if (actions.childNodes.length) content.append(actions);

        openModal(`Détail — ${atelier.titre}`, content);
    } catch (error) {
        handleError(error);
    }
}

/* ------------------------------------------------------------------ */
/* Étudiant                                                            */
/* ------------------------------------------------------------------ */
async function inscrire(atelierId) {
    try {
        await api('/inscriptions', { method: 'POST', body: { atelierId } });
        toast('Inscription confirmée. Votre place est réservée.', 'success');
        await Promise.all([loadCatalogue(), loadMine().catch(() => {})]);
    } catch (error) {
        handleError(error);
    }
}

async function loadMine() {
    if (!session || session.role !== 'ETUDIANT') return;
    const rows = await api('/mes-inscriptions');
    const body = $('#mineBody');
    body.replaceChildren();

    if (!Array.isArray(rows) || rows.length === 0) {
        $('#mineEmpty').classList.remove('hidden');
        return;
    }
    $('#mineEmpty').classList.add('hidden');

    rows.forEach(inscription => {
        const tr = el('tr');

        const atelierCell = el('td');
        atelierCell.append(
            el('span', 'cell-title', inscription.atelierTitre),
            el('span', 'cell-sub', `Inscription n° ${inscription.id}`)
        );

        const dateAtelier = el('td', null, formatDate(inscription.dateAtelier));
        const dateInscription = el('td', null, formatDate(inscription.dateInscription, true));

        const statut = el('td');
        statut.append(inscription.statut === 'CONFIRMEE'
            ? badge('Confirmée', 'badge-ok')
            : badge('Annulée', 'badge-danger'));

        const action = el('td');
        const actions = el('div', 'row-actions');
        const commence = !future(inscription.dateAtelier);

        if (commence) {
            actions.append(btn('Atelier commencé', 'btn-ghost btn-small', null, { disabled: true }));
        } else if (inscription.statut === 'CONFIRMEE') {
            actions.append(btn('Annuler', 'btn-danger btn-small', () => annuler(inscription.id)));
        } else {
            actions.append(btn('Réactiver', 'btn-small', () => reactiver(inscription.atelierId)));
        }
        action.append(actions);
        tr.append(atelierCell, dateAtelier, dateInscription, statut, action);
        body.append(tr);
    });
}

async function annuler(inscriptionId) {
    try {
        await api(`/inscriptions/${inscriptionId}/annulation`, { method: 'PUT' });
        toast('Inscription annulée. La place est de nouveau disponible.', 'success');
        await Promise.all([loadMine(), loadCatalogue()]);
    } catch (error) {
        handleError(error);
    }
}

async function reactiver(atelierId) {
    try {
        await api('/inscriptions', { method: 'POST', body: { atelierId } });
        toast('Inscription réactivée : le même enregistrement est réutilisé.', 'success');
        await Promise.all([loadMine(), loadCatalogue()]);
    } catch (error) {
        handleError(error);
    }
}

/* ------------------------------------------------------------------ */
/* Gestionnaire                                                        */
/* ------------------------------------------------------------------ */
async function loadManager() {
    if (!session || session.role !== 'GESTIONNAIRE') return;
    managerData = await api('/ateliers/tous');
    renderStats(managerData);
    renderManagerTable(managerData);
}

function renderStats(ateliers) {
    const futurs = ateliers.filter(a => !a.commence).length;
    const complets = ateliers.filter(a => a.complet).length;
    const confirmes = ateliers.reduce((total, a) => total + a.inscriptionsConfirmees, 0);
    const stats = $('#stats');
    stats.replaceChildren();

    [['Ateliers', ateliers.length], ['À venir', futurs], ['Complets', complets], ['Inscriptions confirmées', confirmes]]
        .forEach(([label, value]) => {
            const card = el('div', 'stat');
            card.append(el('strong', null, String(value)), el('span', null, label));
            stats.append(card);
        });
}

function etatAtelier(atelier) {
    if (atelier.commence) return badge('Terminé', 'badge-neutral');
    if (atelier.complet) return badge('Complet', 'badge-danger');
    return badge('Disponible', 'badge-ok');
}

function renderManagerTable(ateliers) {
    const body = $('#managerBody');
    body.replaceChildren();

    ateliers.forEach(atelier => {
        const tr = el('tr');

        const titre = el('td');
        titre.append(
            el('span', 'cell-title', atelier.titre),
            el('span', 'cell-sub', [atelier.animateur, atelier.salle].filter(Boolean).join(' · ') || '—')
        );

        const date = el('td', null, formatDate(atelier.dateHeure, true));
        const capacite = el('td', null, String(atelier.capacite));
        const confirmes = el('td', null, String(atelier.inscriptionsConfirmees));
        const places = el('td', null, String(atelier.placesDisponibles));
        const etat = el('td');
        etat.append(etatAtelier(atelier));

        const actionsCell = el('td');
        const actions = el('div', 'row-actions');
        actions.append(
            btn('Modifier', 'btn-ghost btn-small', () => openForm(atelier)),
            btn('Participants', 'btn-ghost btn-small', () => showParticipants(atelier)),
            btn('Supprimer', 'btn-danger btn-small', () => supprimerAtelier(atelier))
        );
        actionsCell.append(actions);

        tr.append(titre, date, capacite, confirmes, places, etat, actionsCell);
        body.append(tr);
    });
}

function openForm(atelier) {
    const form = $('#atelierForm');
    form.reset();
    hideError($('#formError'));
    $('#formPanel').classList.remove('hidden');

    if (atelier) {
        $('#formTitle').textContent = `Modifier — ${atelier.titre}`;
        form.elements.id.value = atelier.id;
        form.elements.titre.value = atelier.titre;
        form.elements.description.value = atelier.description || '';
        form.elements.dateHeure.value = atelier.dateHeure ? atelier.dateHeure.slice(0, 16) : '';
        form.elements.capacite.value = atelier.capacite;
        form.elements.animateur.value = atelier.animateur || '';
        form.elements.salle.value = atelier.salle || '';
        form.elements.niveau.value = atelier.niveau || '';
    } else {
        $('#formTitle').textContent = 'Nouvel atelier';
        form.elements.id.value = '';
        const defaut = new Date(Date.now() + 3 * 24 * 3600 * 1000);
        const local = new Date(defaut.getTime() - defaut.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
        form.elements.dateHeure.value = local;
        form.elements.capacite.value = 10;
    }
    $('#formPanel').scrollIntoView({ behavior: 'smooth', block: 'center' });
}

function fermerFormulaire() {
    $('#formPanel').classList.add('hidden');
    $('#atelierForm').reset();
    hideError($('#formError'));
}

async function soumettreAtelier(event) {
    event.preventDefault();
    const form = event.target;
    const errorNode = $('#formError');
    hideError(errorNode);

    const valeurs = Object.fromEntries(new FormData(form));
    const id = valeurs.id;
    delete valeurs.id;
    valeurs.capacite = Number(valeurs.capacite);

    if (!valeurs.titre || !valeurs.titre.trim()) return showError(errorNode, 'Le titre est obligatoire.');
    if (!valeurs.description || !valeurs.description.trim()) return showError(errorNode, 'La description est obligatoire.');
    if (!valeurs.dateHeure || !future(valeurs.dateHeure)) return showError(errorNode, 'La date doit être dans le futur.');
    if (!Number.isInteger(valeurs.capacite) || valeurs.capacite < 1) return showError(errorNode, 'La capacité doit être strictement positive.');

    try {
        await api('/ateliers' + (id ? '/' + id : ''), {
            method: id ? 'PUT' : 'POST',
            body: valeurs
        });
        toast(id ? 'Atelier modifié.' : 'Atelier créé.', 'success');
        fermerFormulaire();
        await Promise.all([loadManager(), loadCatalogue()]);
    } catch (error) {
        const details = error.details ? ' ' + Object.values(error.details).join(' ') : '';
        showError(errorNode, error.message + details);
    }
}

async function supprimerAtelier(atelier) {
    if (!window.confirm(`Supprimer l'atelier « ${atelier.titre} » ?`)) return;
    try {
        await api(`/ateliers/${atelier.id}`, { method: 'DELETE' });
        toast('Atelier supprimé.', 'success');
        await Promise.all([loadManager(), loadCatalogue()]);
    } catch (error) {
        handleError(error);
    }
}

async function showParticipants(atelier) {
    try {
        const participants = await api(`/ateliers/${atelier.id}/inscriptions`);
        const content = el('div');

        if (!Array.isArray(participants) || participants.length === 0) {
            content.append(el('p', 'empty', 'Aucune inscription pour cet atelier.'));
        } else {
            const wrap = el('div', 'table-wrap');
            const table = el('table', 'data-table');
            const thead = el('thead');
            const headRow = el('tr');
            ['Étudiant', 'Email', 'Date d\'inscription', 'Statut'].forEach(label => headRow.append(el('th', null, label)));
            thead.append(headRow);

            const tbody = el('tbody');
            participants.forEach(p => {
                const tr = el('tr');
                const nom = el('td');
                nom.append(el('span', 'cell-title', p.etudiantNom), el('span', 'cell-sub', `Inscription n° ${p.id}`));
                tr.append(
                    nom,
                    el('td', null, p.etudiantEmail),
                    el('td', null, formatDate(p.dateInscription, true)),
                    el('td')
                );
                tr.lastChild.append(p.statut === 'CONFIRMEE'
                    ? badge('Confirmée', 'badge-ok')
                    : badge('Annulée', 'badge-danger'));
                tbody.append(tr);
            });
            table.append(thead, tbody);
            wrap.append(table);
            content.append(wrap);
        }
        openModal(`Participants — ${atelier.titre}`, content);
    } catch (error) {
        handleError(error);
    }
}

/* ------------------------------------------------------------------ */
/* Authentification                                                    */
/* ------------------------------------------------------------------ */
async function connexion(event) {
    event.preventDefault();
    const form = event.target;
    const errorNode = $('#loginError');
    hideError(errorNode);

    const email = form.elements.email.value.trim();
    const motDePasse = form.elements.motDePasse.value;
    if (!email || !motDePasse) {
        showError(errorNode, 'Renseignez votre email et votre mot de passe.');
        return;
    }

    try {
        await refreshCsrf();
        const resultat = await api('/auth/login', { method: 'POST', body: { email, motDePasse } });
        session = { email: resultat.email, nom: resultat.nom, role: resultat.role };
        await refreshCsrf();
        form.reset();
        renderSession();
        toast(`Bienvenue ${resultat.nom}.`, 'success');
        if (session.role === 'GESTIONNAIRE') {
            $('#gestion').scrollIntoView({ behavior: 'smooth' });
        }
    } catch (error) {
        showError(errorNode, error.message);
    }
}

async function deconnexion() {
    try {
        await api('/auth/logout', { method: 'POST' });
        toast('Session fermée.', 'success');
    } catch (error) {
        if (error.status !== 401) handleError(error);
    } finally {
        session = null;
        csrfToken = '';
        await refreshCsrf().catch(() => {});
        renderSession();
        await loadCatalogue().catch(() => {});
    }
}

/* ------------------------------------------------------------------ */
/* Initialisation                                                      */
/* ------------------------------------------------------------------ */
async function init() {
    await refreshCsrf();
    await loadCatalogue();

    try {
        session = await api('/me');
    } catch (error) {
        if (!(error instanceof ApiError && error.status === 401)) {
            console.warn(error);
        }
        session = null;
    }
    renderSession();

    $('#searchForm').addEventListener('submit', event => {
        event.preventDefault();
        loadCatalogue().catch(handleError);
    });
    $('#loginForm').addEventListener('submit', connexion);
    $('#logout').addEventListener('click', deconnexion);
    $('#newAtelier').addEventListener('click', () => openForm(null));
    $('#cancelEdit').addEventListener('click', fermerFormulaire);
    $('#atelierForm').addEventListener('submit', soumettreAtelier);
    $('#modalClose').addEventListener('click', closeModal);
    $('#modal').addEventListener('click', event => {
        if (event.target === $('#modal')) closeModal();
    });
    document.addEventListener('keydown', event => {
        if (event.key === 'Escape' && !$('#modal').classList.contains('hidden')) closeModal();
    });
    $$('[data-fill]').forEach(button => {
        button.addEventListener('click', () => {
            const [email, motDePasse] = button.dataset.fill.split('|');
            $('#loginEmail').value = email;
            $('#loginPassword').value = motDePasse;
        });
    });
}

init().catch(error => {
    console.error(error);
    toast('L\'application n\'a pas pu joindre l\'API : ' + error.message, 'error');
});
