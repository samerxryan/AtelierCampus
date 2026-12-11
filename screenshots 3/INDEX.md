# Index des preuves visuelles — Partie 3

Les images ci-dessous sont des captures réelles de l’application AtelierCampus exécutée localement, de ses réponses HTTP ou du code ouvert dans l’IDE. Aucun résultat synthétique n’a été ajouté aux captures. Les captures de test correspondent aux rapports Surefire du lancement final (45 tests).

| Fichier | Preuve observée |
|---|---|
| `01-Code/01-atelierrepository-jpql-verrou.jpg` | Code réel du repository : JPQL paramétré, statut d’inscription et verrou pessimiste. Capture de l’IDE. |
| `01-Code/02-partie3-tests-integration.jpg` | Code réel des tests API/Spring : couverture CRUD, validation, sécurité et concurrence. Capture de l’IDE. |
| `02-Backend/01-persistance-apres-redemarrage-serveur.png` | Deux inscriptions relues après l’arrêt puis le redémarrage réel du jar/Tomcat embarqué. |
| `02-Backend/02-reponse-json-catalogue-base-reelle.png` | Réponse JSON observée depuis l’API adossée à H2. |
| `03-Frontend/01-catalogue-application-reelle.png` | Catalogue du frontend connecté à l’API locale. |
| `03-Frontend/02-espace-etudiant.png` | Espace et historique étudiant. |
| `03-Frontend/02-inscription-etudiant-confirmee.png` | Inscription confirmée sur l’application. |
| `03-Frontend/03-annulation-et-place-liberee.png` | Annulation et libération de la place dans l’application. |
| `03-Frontend/03-recherche-jpql.png` | Parcours de recherche du catalogue. |
| `03-Frontend/04-detail-places-disponibles.png` | Détail atelier et places restantes. |
| `03-Frontend/04-tableau-gestionnaire-reel.png`, `05-tableau-gestionnaire.png` | Tableau du gestionnaire. |
| `03-Frontend/06-consultation-inscrits.png` | Consultation des inscrits par le gestionnaire. |
| `03-Frontend/07-creation-crud.png`, `08-modification-crud.png` | Création puis modification via l’interface de gestion. |
| `04-Security/01-resultats-securite-http.png` | Réponses réelles : 401 non authentifié, 403 rôle/CSRF, 404 absent. |
| `04-Security/02-recherche-jpql-contre-injection.png` | Saisie SQLi de recherche traitée comme donnée, sans résultat. |
| `04-Security/03-protection-xss-rendu-texte.png` | Charge de test XSS affichée comme texte et aucun élément image injecté. L’atelier temporaire a ensuite été supprimé. |
| `04-Security/04-resultats-http-suite-suite.png` | Réponses 403 à la modification d’une inscription d’autrui et 400 à des données invalides. |
| `05-Concurrency/01-resultats-surefire-dans-navigateur.png` | Sommaire final des tests Surefire réel, visible sur la page de vérification. |
| `05-Concurrency/02-test-concurrence-et-suite-complete.png`, `02-test-derniere-place-201-409.png` | Cas de concurrence réussi : une réponse 201, une réponse 409, une seule inscription confirmée. |

Le dossier `screenshots 3/` reprend les mêmes preuves pour faciliter leur réutilisation dans un rapport ultérieur.
