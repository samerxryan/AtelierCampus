# Schéma de base de données — AtelierCampus Partie 3

## Tables

### `etudiants`

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | `BIGINT` | PK, identité |
| `nom` | `VARCHAR(100)` | NOT NULL |
| `email` | `VARCHAR(150)` | NOT NULL, UNIQUE |
| `mot_de_passe` | `VARCHAR(100)` | NOT NULL, BCrypt |
| `role` | `ENUM('ETUDIANT','GESTIONNAIRE')` | NOT NULL |

### `ateliers`

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | `BIGINT` | PK, identité |
| `titre` | `VARCHAR(180)` | NOT NULL |
| `description` | `VARCHAR(4000)` | NOT NULL |
| `date_heure` | `TIMESTAMP` | NOT NULL |
| `capacite` | `INTEGER` | NOT NULL, `> 0` |
| `animateur` | `VARCHAR(200)` | nullable |
| `salle` | `VARCHAR(100)` | nullable |
| `niveau` | `VARCHAR(50)` | nullable |

### `inscriptions`

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | `BIGINT` | PK, identité |
| `etudiant_id` | `BIGINT` | NOT NULL, FK → `etudiants.id` |
| `atelier_id` | `BIGINT` | NOT NULL, FK → `ateliers.id` |
| `date_inscription` | `TIMESTAMP` | NOT NULL |
| `statut` | `ENUM('CONFIRMEE','ANNULEE')` | NOT NULL |

Contraintes supplémentaires :

- `UNIQUE (etudiant_id, atelier_id)` ;
- index `(atelier_id, statut)`.

## Choix de conception

- La clé étrangère et l’unicité sont portées par `inscriptions`, côté
  propriétaire des `@ManyToOne`.
- Les collections `@OneToMany` sont en `mappedBy` et n’ajoutent aucune colonne.
- Le statut est stocké en texte (`EnumType.STRING`) pour rester lisible.
- Le mot de passe n’est jamais chargé dans un DTO de réponse.

## Scripts

- `database/schema.sql`
- `database/data.sql`
- `database/README.md`
