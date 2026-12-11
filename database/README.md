# Base de données — AtelierCampus Partie 3

Deux mécanismes coexistent, volontairement :

1. **Exécution normale** : Hibernate (`spring.jpa.hibernate.ddl-auto=update`) crée
   ou met à jour le schéma, puis `SeedData` insère le jeu de démonstration si les
   tables sont vides.
2. **Scripts fournis** : `schema.sql` et `data.sql` documentent le schéma et
   permettent une initialisation manuelle dans H2.

## Fichiers

| Fichier | Rôle |
|---|---|
| `schema.sql` | tables `etudiants`, `ateliers`, `inscriptions`, contraintes et index |
| `data.sql` | 6 comptes BCrypt, 4 ateliers, 5 inscriptions |
| `ateliercampus-p3.mv.db` | base H2 locale créée à l’exécution (non versionnée) |

## Contraintes

- `etudiants.email` : unique.
- `inscriptions (etudiant_id, atelier_id)` : unique.
- `inscriptions.atelier_id` et `etudiant_id` : clés étrangères `NOT NULL`.
- `ateliers.capacite > 0`.
- Index `(atelier_id, statut)` pour le comptage des places confirmées.

## Réinitialisation

```powershell
# Application arrêtée
Remove-Item database\ateliercampus-p3* -Force
java -jar target\AtelierCampus.jar
```

Le seed Java réinsère alors les données avec des dates relatives au démarrage.

## Initialisation manuelle (optionnelle)

```powershell
java -cp "$env:USERPROFILE\.m2\repository\com\h2database\h2\2.3.232\h2-2.3.232.jar" `
  org.h2.tools.RunScript `
  -url "jdbc:h2:file:./database/ateliercampus-p3" -user sa -password "" `
  -script database/schema.sql
java -cp "$env:USERPROFILE\.m2\repository\com\h2database\h2\2.3.232\h2-2.3.232.jar" `
  org.h2.tools.RunScript `
  -url "jdbc:h2:file:./database/ateliercampus-p3" -user sa -password "" `
  -script database/data.sql
```

Les mots de passe de `data.sql` sont des condensats BCrypt de démonstration :
`Etudiant2026!` pour les étudiants, `Gestionnaire2026!` pour le gestionnaire.
