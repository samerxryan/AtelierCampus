# Architecture — AtelierCampus Partie 3

## Vue d’ensemble

L’application est un monolithe Spring Boot exposant une API REST JSON et une
interface statique. Elle reprend le domaine de la Partie 2 (ateliers,
étudiants, inscriptions) mais remplace la persistance JDBC et les Servlets/JSP
par Spring Data JPA et Spring MVC.

```text
Navigateur
   │  HTML/CSS/JS + Fetch API (cookie de session, X-CSRF-TOKEN)
   ▼
Spring Security (filtres session, CSRF, autorisations)
   ▼
Contrôleurs REST (@RestController)
   ▼
DTO + Bean Validation
   ▼
Services métier (@Transactional)
   ▼
Repositories Spring Data JPA (JPQL, verrous pessimistes)
   ▼
Entités JPA (Etudiant, Atelier, Inscription)
   ▼
H2 fichier
```

## Packages

| Package | Responsabilité |
|---|---|
| `entity` | modèle persistant, relations et contraintes |
| `repository` | accès aux données, JPQL paramétré, verrous |
| `service` | règles métier et frontières transactionnelles |
| `controller` | contrat HTTP, codes de statut, DTO |
| `dto` | requêtes/réponses, aucun cycle JSON |
| `security` | authentification, CSRF, rôles, 401/403 |
| `exception` | `ApiException`, gestionnaire global |
| `config` | seed idempotent |

## Relations

- `Inscription` → `Etudiant` : `@ManyToOne(optional = false)`.
- `Inscription` → `Atelier` : `@ManyToOne(optional = false)`.
- `Etudiant.inscriptions` et `Atelier.inscriptions` :
  `@OneToMany(mappedBy = ...)`, côtés inverses.
- Contrainte `UNIQUE (etudiant_id, atelier_id)`.
- Index `(atelier_id, statut)`.

## Flux d’une inscription

1. Le navigateur envoie `POST /api/inscriptions` avec le cookie de session et
   `X-CSRF-TOKEN`.
2. Spring Security vérifie la session, le jeton CSRF et le rôle `ETUDIANT`.
3. `InscriptionController` transmet l’email issu de la session et l’`atelierId`.
4. `InscriptionService.inscrire` ouvre une transaction, verrouille la ligne
   atelier (`SELECT ... FOR UPDATE`), vérifie la date, le doublon et la capacité.
5. L’inscription est enregistrée et flushée, puis convertie en DTO.
6. La réponse `201` contient l’inscription ; un conflit renvoie `409`.

## Diagrammes

- `documentation/diagrams/partie3/architecture-couches.png`
- `documentation/diagrams/partie3/modele-donnees.png`
- `documentation/diagrams/partie3/sequence-inscription.png`
- `documentation/diagrams/partie3/concurrence.png`
