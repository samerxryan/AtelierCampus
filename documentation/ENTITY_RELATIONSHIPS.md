# Relations entre entités

`Inscription.etudiant` et `Inscription.atelier` sont les deux associations `ManyToOne` propriétaires: leurs colonnes de jointure `etudiant_id` et `atelier_id` stockent les clés étrangères. `Etudiant.inscriptions` et `Atelier.inscriptions` sont les côtés inverses `OneToMany`, définis par `mappedBy`. Les DTO API évitent de sérialiser les associations bidirectionnelles et donc les cycles JSON.

```mermaid
erDiagram
  ETUDIANTS ||--o{ INSCRIPTIONS : "possède"
  ATELIERS ||--o{ INSCRIPTIONS : "reçoit"
  ETUDIANTS { BIGINT id PK STRING nom STRING email UK STRING mot_de_passe STRING role }
  ATELIERS { BIGINT id PK STRING titre STRING description DATETIME date_heure INT capacite }
  INSCRIPTIONS { BIGINT id PK BIGINT etudiant_id FK BIGINT atelier_id FK DATETIME date_inscription STRING statut }
```
