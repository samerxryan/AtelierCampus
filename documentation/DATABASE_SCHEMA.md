# Schéma de données JPA

| Table | Champs essentiels | Contraintes |
|---|---|---|
| `etudiants` | `id`, `nom`, `email`, `mot_de_passe`, `role` | email unique; validation métier; mot de passe haché avec BCrypt |
| `ateliers` | `id`, `titre`, `description_courte`, `description`, `date_heure`, `capacite`, `animateur`, `salle`, `niveau` | description et date requises; capacité positive; validations Jakarta |
| `inscriptions` | `id`, `etudiant_id`, `atelier_id`, `date_inscription`, `statut` | deux FK non nulles; couple étudiant/atelier unique; enum texte; index atelier/statut |

Le schéma effectif est généré par Hibernate (`ddl-auto=update`) depuis les annotations JPA. Le fichier `../database/partie3-schema.sql` fournit un schéma SQL de référence pour H2; il n'est pas le mécanisme d'initialisation de l'application. L'initialisation de démonstration est assurée par `SeedData`; la connexion utilise un H2 fichier distinct de la base historique.
