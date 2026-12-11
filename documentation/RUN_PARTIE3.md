# Lancer AtelierCampus — Partie 3

## Prérequis

- JDK 17 installé et disponible avec `java -version`.
- Windows pour `mvnw.cmd`, ou Maven compatible pour `mvn`.

## Lancer l’application

Depuis la racine du dépôt, construire le jar et le démarrer :

```powershell
./mvnw.cmd clean package
java -jar target/AtelierCampus-P3.jar
```

Puis ouvrir `http://localhost:8080/`. Tomcat est embarqué. La base H2 fichier est créée sous `./database/ateliercampus-p3`; elle conserve les données entre redémarrages. Le chemin est relatif au répertoire de lancement. Ne pas lancer deux copies simultanément depuis des répertoires différents si l’on veut consulter la même base.

Dans l’archive finale, `run-partie3.bat` lance le jar livré à la racine. Le JDK 17 reste nécessaire.

## Tests

```powershell
./mvnw.cmd test
```

Le dernier lancement vérifié a exécuté 45 tests : 45 réussis, aucun échec, aucune erreur, aucun test ignoré. Le résumé utilisé par la page `/verification.html` est produit à partir des rapports XML Surefire par `scripts/generer-bilan-tests-partie3.py`.

## Comptes de démonstration

Les comptes d’essai et rôles sont décrits dans [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md). Les mots de passe sont réservés à la démonstration locale.

## Livrables et preuves

- Rapport final : `rapport/Rapport_Technique_AtelierCampus_Partie_3.pdf`.
- Captures originales et leur description : `evidence/screenshots/` et [son index](../evidence/screenshots/INDEX.md).
- Diagrammes : `documentation/diagrams/`.
- Contrat API et collection Postman : `AtelierCampus_API.md` et `AtelierCampus_API.postman_collection.json`.
- Script SQL de référence : `../database/partie3-schema.sql`. Hibernate gère le schéma en exécution avec `ddl-auto=update`.

La base de démonstration incluse n’est pas requise : H2 la crée au premier démarrage. Les fichiers de base locaux sont ignorés par Git et ne sont pas inclus dans l’archive de livraison.
