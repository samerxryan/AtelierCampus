# Audit de l'existant Partie 2

## Périmètre vérifié

L'audit porte sur le dépôt présent au démarrage de la migration, notamment les sources `src/main/java`, tests `src/test/java`, les DAO JDBC, scripts SQL, configuration Maven et pages du projet conservées dans Git. La Partie 2 était une application Java 17/Maven orientée Servlet/JSP avec des services, DAO JDBC, H2 et contrôles de sécurité côté web.

## Architecture et fonctionnalités observées

Les sources comprennent les modèles `Etudiant`, `Atelier`, `Inscription`; DAO `EtudiantDao`, `AtelierDao`, `InscriptionDao`; services métier; Servlet de traitement et filtres de sécurité; utilitaires de validation; ainsi que les tests unitaires et d'intégration hérités. Le code Partie 2 contient authentification par hachage BCrypt, contrôles de rôle/session et jeton CSRF dans le flux web. Les DAO utilisent JDBC et les ressources H2. Le code de cette migration conserve ces sources historiques pour traçabilité et compatibilité de compilation; le point d'entrée Partie 3 est Spring Boot.

## Modèle de données historique

Le schéma existant représente des étudiants, ateliers et inscriptions, cette dernière reliant l'étudiant à l'atelier et portant la date et le statut. Les scripts historiques emploient une syntaxe H2 propre à la Partie 2 et des dates fixes de démonstration. La Partie 3 utilise son schéma JPA dans une base H2 fichier séparée afin de ne pas mélanger les états JDBC antérieurs.

## Sécurité historique

Les sources montrent le contrôle d'authentification, de rôle et de session ainsi qu'une protection CSRF pour les formulaires existants. Les protections web héritées ne sont pas automatiquement considérées comme activées dans Spring Boot: l'application Partie 3 définit explicitement ses propres filtres Spring Security, session, rôles, CSRF, validation et DTO.

## Stratégie de migration et éléments conservés

La migration garde les trois modèles métier et les règles de capacité/inscription, remplace l'accès API de la nouvelle application par Spring Data JPA et garde les anciens packages `dao`, `service` et `web` dans les sources. Les nouvelles routes REST passent par DTO, services transactionnels et repositories JPA. Les JSP deviennent une interface HTML/CSS/JavaScript qui appelle les routes REST.

## Vérification

Ce document décrit les éléments visibles dans le dépôt, sans prétendre que les fonctionnalités historiques ont été rejouées durant cet audit. Les résultats Partie 3 sont consignés après exécution dans le rapport et dans `evidence/screenshots/INDEX.md`.
