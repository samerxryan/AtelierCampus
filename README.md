# AtelierCampus — Partie 3

Application de gestion des inscriptions aux ateliers de cybersécurité de l’Université Centrale.
La Partie 3 remplace la couche Servlet/JSP/JDBC de la Partie 2 par une application
**Spring Boot 3.5**, **Spring Data JPA**, une **API REST JSON** et **Spring Security**.

> Livrable exécutable : `target/AtelierCampus.jar`  
> Archive finale : `Samer_Rayen_Ncib_JEE_P3.zip`  
> Rapport : `rapport/Rapport_Technique_AtelierCampus_Partie_3.pdf` (version éditable `.docx` fournie)

---

## 1. Démarrage rapide

Prérequis : **JDK 17** et, pour recompiler, le wrapper Maven fourni (`mvnw.cmd`).

```powershell
# Depuis la racine du projet
java -jar target\AtelierCampus.jar
```

Ouvrir <http://localhost:8080/>. La base H2 est créée automatiquement dans
`database/ateliercampus-p3.mv.db` et initialisée avec le jeu de démonstration au
premier démarrage.

Recompiler et exécuter tous les tests :

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean package
```

Le build produit `target/AtelierCampus.jar` (nom imposé par le `finalName` du
`pom.xml`). Les 36 tests automatisés doivent afficher
`Tests run: 36, Failures: 0, Errors: 0, Skipped: 0`.

### Réinitialiser les données de démonstration

Arrêter l’application, supprimer les fichiers H2, puis redémarrer :

```powershell
Remove-Item database\ateliercampus-p3* -Force
java -jar target\AtelierCampus.jar
```

Le `SeedData` ne s’exécute que si les tables sont vides : aucune donnée
existante n’est écrasée lors d’un redémarrage normal.

---

## 2. Comptes de démonstration

Tous les mots de passe sont stockés en **BCrypt (coût 12)** et ne sont jamais
renvoyés par l’API.

| Rôle | Nom | Email | Mot de passe |
|---|---|---|---|
| Étudiant | Ahmed Ben Ali | `ahmed@gmail.com` | `Etudiant2026!` |
| Étudiant | Mohamed Trabelsi | `mohamed@gmail.com` | `Etudiant2026!` |
| Étudiant | Sami Mansour | `sami@gmail.com` | `Etudiant2026!` |
| Étudiant | Youssef Amri | `youssef@gmail.com` | `Etudiant2026!` |
| Étudiant | Karim Saidi | `karim@gmail.com` | `Etudiant2026!` |
| Gestionnaire | Gestionnaire AtelierCampus | `gestionnaire@ateliercampus.tn` | `Gestionnaire2026!` |

Détail dans [`documentation/DEMO_ACCOUNTS.md`](documentation/DEMO_ACCOUNTS.md).

### Jeu de données initial

- **4 ateliers** : deux futurs disponibles, un futur complet (capacité 3, trois
  confirmations), un atelier passé.
- **5 inscriptions** : quatre confirmées et une annulée (Youssef, atelier web),
  ce qui permet de démontrer la réactivation sans créer de doublon.
- Dates calculées par rapport au démarrage pour que les scénarios restent
  valides.

---

## 3. Architecture

```text
src/main/java/com/ateliercampus/
  AtelierCampusApplication.java
  config/SeedData.java              initialisation idempotente
  entity/                          Etudiant, Atelier, Inscription, Role
  repository/                      Spring Data JPA + JPQL paramétré + verrous
  service/                         AtelierService, InscriptionService,
                                   AuthentificationService
  controller/                      AtelierController, InscriptionController,
                                   AuthController
  dto/                             records de requête/réponse (aucun cycle JSON)
  exception/                       ApiException, GlobalExceptionHandler
  security/                        SecurityConfig (session, CSRF, rôles, 401/403)
src/main/resources/
  application.properties
  static/                          interface web (HTML/CSS/JS) + vérifications
```

La couche `dao/`, `model/`, `web/`, les Servlets et les JSP de la Partie 2 ne
sont **plus compilés** : la persistance passe exclusivement par Spring Data JPA.

Diagrammes : [`documentation/diagrams/partie3/`](documentation/diagrams/partie3/).

### Modèle de données

Trois entités :

- `Etudiant` (`id`, `nom`, `email` unique, `mot_de_passe` BCrypt, `role`) ;
- `Atelier` (`id`, `titre`, `description`, `date_heure`, `capacite`,
  `animateur`, `salle`, `niveau`) ;
- `Inscription` (`id`, `etudiant_id`, `atelier_id`, `date_inscription`,
  `statut`).

`Inscription` est le **côté propriétaire** des deux associations `@ManyToOne`.
Les collections `@OneToMany(mappedBy = ...)` de `Etudiant` et `Atelier` sont les
côtés inverses. Contraintes :

- `UNIQUE (etudiant_id, atelier_id)` : un seul enregistrement par couple ;
- `INDEX (atelier_id, statut)` pour le comptage des places ;
- clés étrangères `NOT NULL`.

Les DTO (`AtelierDto`, `InscriptionDto`, `MeResponse`, etc.) évitent les boucles
JSON et n’exposent jamais `motDePasse`.

---

## 4. API REST

Base : `http://localhost:8080/api`. Les écritures exigent le cookie de session
**et** l’en-tête CSRF `X-CSRF-TOKEN`.

| Méthode | Chemin | Accès | Succès | Rôle / remarque |
|---|---|---|---|---|
| `GET` | `/csrf` | public | 200 | renvoie `{token, headerName}` |
| `POST` | `/auth/login` | public + CSRF | 200 | régénère l’ID de session |
| `POST` | `/auth/logout` | authentifié + CSRF | 204 | invalide la session |
| `GET` | `/me` | authentifié | 200 | profil courant |
| `GET` | `/ateliers` | public | 200 | catalogue futur disponible, `?q=` |
| `GET` | `/ateliers/recherche?q=` | public | 200/400 | recherche JPQL par titre |
| `GET` | `/ateliers/{id}` | public | 200/404 | détail |
| `GET` | `/ateliers/tous` | GESTIONNAIRE | 200/403 | vue complète |
| `POST` | `/ateliers` | GESTIONNAIRE + CSRF | 201/400/403 | création, `Location` |
| `PUT` | `/ateliers/{id}` | GESTIONNAIRE + CSRF | 200/400/404/409 | modification |
| `DELETE` | `/ateliers/{id}` | GESTIONNAIRE + CSRF | 204/404/409 | refus si confirmés |
| `GET` | `/ateliers/{id}/inscriptions` | GESTIONNAIRE | 200/403/404 | participants |
| `GET` | `/ateliers/{id}/inscrits` | GESTIONNAIRE | 200 | alias historique |
| `POST` | `/inscriptions` | ETUDIANT + CSRF | 201/400/403/409 | réserve une place |
| `PUT` | `/inscriptions/{id}/annulation` | propriétaire + CSRF | 200/403/404/409 | libère la place |
| `GET` | `/mes-inscriptions` | ETUDIANT | 200 | historique, `?confirmees=true` |

Codes d’erreur normalisés : `400` validation, `401` session absente, `403`
rôle/CSRF/propriété, `404` ressource inconnue, `409` règle métier (complet,
déjà commencé, doublon, capacité, suppression).

Spécification complète : [`documentation/api/openapi.yaml`](documentation/api/openapi.yaml).  
Collection Postman : [`documentation/AtelierCampus_Partie3.postman_collection.json`](documentation/AtelierCampus_Partie3.postman_collection.json).  
Environnement : [`documentation/AtelierCampus_Partie3.postman_environment.json`](documentation/AtelierCampus_Partie3.postman_environment.json).

---

## 5. Sécurité

- **Session HTTP** : cookie `JSESSIONID` HttpOnly, SameSite=Strict, timeout 30 min.
- **BCrypt coût 12** : les mots de passe en clair ne sont jamais stockés.
- **Régénération de session** à la connexion (`changeSessionId`) contre la
  fixation de session.
- **Déconnexion** : session invalidée, cookie supprimé, contexte effacé.
- **CSRF actif** sur toutes les méthodes d’écriture, jeton en session et en-tête
  `X-CSRF-TOKEN`. Une écriture sans jeton reçoit `403`.
- **Autorisations par rôle** : `GESTIONNAIRE` pour l’administration,
  `ETUDIANT` pour les inscriptions.
- **Contrôle de propriété** : l’email vient de la session ; un étudiant ne peut
  pas annuler l’inscription d’un autre (`403`).
- **Réponses JSON 401/403** uniformes, sans fuite de stack trace.

---

## 6. Règles métier et concurrence

- Catalogue public : uniquement les ateliers **futurs** avec
  `confirmés < capacité`; les inscriptions `ANNULEE` ne comptent pas.
- Inscription refusée si atelier passé, complet, ou si l’étudiant est déjà
  confirmé.
- Réactivation : une inscription annulée est réutilisée (même `id`), sans
  doublon.
- Annulation : réservée au propriétaire et impossible après le début.
- Capacité : ne peut pas descendre sous le nombre de confirmés (`409`).
- Suppression : refusée s’il reste des confirmés (`409`) ; les annulées sont
  purgées.
- **Verrou pessimiste** `SELECT ... FOR UPDATE` sur la ligne atelier avant le
  comptage. Deux inscriptions simultanées sur la dernière place produisent
  exactement **un 201 et un 409**, avec une seule ligne `CONFIRMEE`.
- La contrainte `UNIQUE (etudiant_id, atelier_id)` est la seconde ligne de
  défense.

Preuves : `ConcurrenceTest` (JUnit), `scripts/test-concurrence-http.mjs` (HTTP
réel), `evidence/concurrence-http.json`.

---

## 7. Tests et vérifications

```powershell
.\mvnw.cmd test
```

| Suite | Tests | Résultat |
|---|---:|---|
| `Partie3ApiTest` | 35 | 35 réussis |
| `ConcurrenceTest` | 1 | 1 réussi |
| **Total** | **36** | **36 réussis, 0 échec, 0 erreur** |

La matrice couvre notamment : catalogue filtré, recherche JPQL paramétrée
(y compris tentative d’injection), détail, CRUD gestionnaire, validation 400,
401/403 rôle et CSRF, propriété, doublon, atelier complet/passé, annulation et
réactivation, participants, absence de mot de passe dans les réponses, et
concurrence.

Détail : [`documentation/RESULTATS_TESTS.md`](documentation/RESULTATS_TESTS.md).

La page <http://localhost:8080/verification.html> exécute de vraies requêtes
HTTP contre l’application et affiche les statuts observés. Les captures du
dossier [`documentation/screenshots/partie3/`](documentation/screenshots/partie3/)
proviennent de l’application réellement démarrée (Chrome headless via
Playwright) ; le journal des captures est fourni.

---

## 8. Base de données, scripts et exploitation

- URL par défaut :
  `jdbc:h2:file:./database/ateliercampus-p3;AUTO_SERVER=TRUE;LOCK_TIMEOUT=10000`
- Surcharge possible : `ATELIERCAMPUS_JDBC_URL`, `ATELIERCAMPUS_DB_USER`,
  `ATELIERCAMPUS_DB_PASSWORD`, `PORT`.
- Schéma SQL : [`database/schema.sql`](database/schema.sql)
- Données de démonstration : [`database/data.sql`](database/data.sql)
- Le schéma est aussi maintenu par Hibernate (`ddl-auto=update`) et le seed Java
  au premier démarrage.

```powershell
# Exemple de lancement sur un autre port
$env:PORT = 8081
java -jar target\AtelierCampus.jar
```

---

## 9. Livrables

| Élément | Emplacement |
|---|---|
| JAR exécutable | `target/AtelierCampus.jar` |
| Rapport PDF | `rapport/Rapport_Technique_AtelierCampus_Partie_3.pdf` |
| Rapport éditable | `rapport/Rapport_Technique_AtelierCampus_Partie_3.docx` |
| Captures réelles | `documentation/screenshots/partie3/` |
| OpenAPI | `documentation/api/openapi.yaml` |
| Postman | `documentation/AtelierCampus_Partie3.postman_collection.json` |
| Preuve de concurrence | `evidence/concurrence-http.json` |
| Archive finale | `Samer_Rayen_Ncib_JEE_P3.zip` |

---

## 10. Limites assumées

- Base **H2 fichier** locale : aucun déploiement sur un SGBD de production n’a
  été réalisé. Le schéma est portable mais les scripts fournis ciblent H2.
- La migration automatique des données historiques de la Partie 2 n’est pas
  fournie ; le seed Partie 3 est reproductible et documenté.
- L’interface web est un démonstrateur pédagogique, pas une application
  multi-tenant de production.
- Les captures correspondent à un environnement Windows local (Chrome headless,
  JDK 17) ; les chemins et dates peuvent différer lors d’une réexécution.
