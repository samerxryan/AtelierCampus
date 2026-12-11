# Résultats des tests — AtelierCampus Partie 3

## Commande exécutée

```powershell
.\mvnw.cmd clean package
```

## Synthèse Surefire

| Suite | Tests | Réussis | Échecs | Erreurs | Ignorés | Durée |
|---|---:|---:|---:|---:|---:|---:|
| `Partie3ApiTest` | 35 | 35 | 0 | 0 | 0 | 7,9 s |
| `ConcurrenceTest` | 1 | 1 | 0 | 0 | 0 | 20,9 s |
| **Total** | **36** | **36** | **0** | **0** | **0** | — |

Rapports bruts : `target/surefire-reports/`. Le build se termine par
`BUILD SUCCESS` et produit `target/AtelierCampus.jar`.

## Matrice fonctionnelle

### Catalogue et lecture

- `cataloguePublicNeContientQueLesAteliersFutursDisponibles`
- `rechercheParTitreFiltreLeCatalogue`
- `detailAtelierExposeLesPlacesDisponibles`
- `detailAtelierCompletSignaleZeroPlace`
- `atelierInconnuRetourne404`
- `rechercheJpqlParametreeRetourneLeResultatAttendu` (dont `' OR 1=1 --`)
- `inscriptionJpqlConfirmeesNeRetourneQueLesConfirmees`

### Sécurité

- `accesNonAuthentifieRetourne401`
- `etudiantNePeutPasCreerAtelier403`
- `etudiantNePeutPasListerLesParticipants403`
- `mutationSansJetonCsrfEstRefusee`
- `loginPuisMePuisLogoutGerentLaSession`
- `mauvaisMotDePasseRetourne401`
- `motsDePasseStockesEnBCryptEtJamaisExposes`
- `gestionnaireNePeutPasAccederAuxEndpointsEtudiants`
- `annulationDUneInscriptionDUnAutreEtudiantRetourne403`

### CRUD gestionnaire

- `gestionnaireCreeModifieEtSupprimeUnAtelier`
- `validationAtelierInvalideRetourne400`
- `reductionCapaciteSousConfirmesRetourne409`
- `suppressionAtelierAvecConfirmesRetourne409`
- `suppressionAtelierSansConfirmesReussit`
- `suppressionPurgeLesInscriptionsAnnulees`
- `vueCompleteReserveeAuGestionnaire`
- `gestionnaireConsulteLesParticipants`
- `champsObligatoiresEtDatePasseeSontRefuses`

### Inscriptions

- `inscriptionConfirmeeRetourne201`
- `inscriptionAtelierCompletRetourne409`
- `inscriptionAtelierPasseRetourne409`
- `doublonRetourne409SansAjouterDeLigne`
- `annulationPuisReactivationReutiliseLeMemeIdentifiant`
- `mesInscriptionsRetourneLHistoriqueEtLeFiltreConfirmees`
- `annulationLibereUnePlacePuisReactivationLaReprend`
- `jeuDeDemonstrationConformeAuCahierDesCharges`
- `endpointRechercheTitreEstPublic`
- `reponseNeContientPasDeMotDePasse`

### Concurrence

- `deuxInscriptionsSimultaneesSurLaDernierePlaceDonnentUn201EtUn409`

Le test `ConcurrenceTest` n’est pas `@Transactional` : chaque requête MockMvc
ouvre sa propre transaction, ce qui permet d’observer réellement le verrou
pessimiste. Il vérifie :

1. les statuts sont exactement `[201, 409]` ;
2. une seule inscription `CONFIRMEE` existe pour l’atelier de capacité 1 ;
3. le corps du `409` contient le message « complet ».

## Preuve HTTP réelle

Script : `scripts/test-concurrence-http.mjs`  
Sortie : `evidence/concurrence-http.json`

Résultat observé le 2026-12-11 :

```text
[création atelier capacité 1] HTTP 201
[karim POST /api/inscriptions] HTTP 409
[youssef POST /api/inscriptions] HTTP 201
[participants (gestionnaire)] HTTP 200
Statuts observés : 201 / 409 — inscriptions confirmées : 1
```

Les deux requêtes sont lancées par `Promise.all` après deux connexions
distinctes (deux jars de cookies), puis la liste des participants est relue avec
la session du gestionnaire.

## Vérifications visuelles

`documentation/screenshots/partie3/` contient 18 captures réelles prises sur
l’application démarrée (Chrome headless via Playwright) :

- catalogue, recherche, détail ;
- connexion, espace étudiant, inscription, annulation, réactivation ;
- tableau de bord, formulaire, création, suppression, participants ;
- réponses 400/401/403/404, CSRF, propriété, 409, concurrence ;
- réponses JSON brutes 401 et 404.

Le journal `JOURNAL_CAPTURES.json` associe chaque fichier à sa description et à
son horodatage.

## Limites

- Les tests utilisent H2 (mémoire pour les tests, fichier pour l’exécution).
- Aucun test de charge prolongée ni déploiement sur un SGBD externe.
- La migration des données historiques de la Partie 2 n’est pas automatisée.
