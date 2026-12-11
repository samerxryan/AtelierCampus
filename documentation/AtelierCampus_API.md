# API AtelierCampus Partie 3

Base URL: `http://localhost:8080`. Les endpoints privés utilisent la session cookie. Obtenir d'abord `GET /api/csrf`, puis envoyer le champ `token` dans le header nommé par `headerName` (par défaut `X-CSRF-TOKEN`) sur chaque méthode modifiant l'état.

| Méthode et route | Accès | Requête | Réponse |
|---|---|---|---|
| GET `/api/ateliers?q=web` | public | filtre facultatif | 200 liste et places restantes |
| GET `/api/ateliers/{id}` | public | — | 200 détail; 404 absent |
| POST `/api/auth/login` | public + CSRF | `{ "email":"…", "motDePasse":"…" }` | 200 session, rôle; 401 identifiants faux |
| POST `/api/auth/logout` | session + CSRF | — | 204 |
| POST `/api/ateliers` | gestionnaire + CSRF | titre, description, dateHeure ISO, capacite | 201 |
| PUT `/api/ateliers/{id}` | gestionnaire + CSRF | mêmes champs | 200, 404, 409 si capacité trop basse |
| DELETE `/api/ateliers/{id}` | gestionnaire + CSRF | — | 204 ou 409 si inscriptions confirmées |
| GET `/api/ateliers/{id}/inscrits` | gestionnaire | — | 200 liste |
| POST `/api/inscriptions` | étudiant + CSRF | `{ "atelierId": 1 }` | 201; 409 si complet/doublon |
| PUT `/api/inscriptions/{id}/annulation` | étudiant propriétaire + CSRF | — | 200 ou 403 si autre propriétaire |
| GET `/api/mes-inscriptions` | étudiant | — | 200 liste confirmée |

Les erreurs de validation sont 400, absence de session 401, rôle insuffisant 403, ressource inconnue 404 et conflit métier 409. Les mots de passe de démonstration sont listés dans `documentation/DEMO_ACCOUNTS.md`.
