# Diagrammes de séquence

## Inscription
```mermaid
sequenceDiagram
  actor E as Étudiant
  participant S as Spring Security
  participant C as API Controller
  participant M as P3Service @Transactional
  participant R as Repositories JPA
  E->>S: POST /api/inscriptions + session + CSRF
  S->>C: identité authentifiée
  C->>M: book(email, atelierId)
  M->>R: verrou pessimiste de l'atelier
  M->>R: vérifier doublon et places confirmées
  M->>R: créer ou réactiver inscription
  R-->>E: DTO (201)
```

## Annulation
```mermaid
sequenceDiagram
  actor E as Étudiant
  participant C as API
  participant M as P3Service @Transactional
  participant R as JPA
  E->>C: PUT /api/inscriptions/{id}/annulation
  C->>M: cancel(email, id)
  M->>R: charger inscription et atelier
  M->>M: vérifier propriétaire et date
  M->>R: verrouiller atelier, statut ANNULEE
  R-->>E: DTO mis à jour (200)
```

## Authentification et contrôle
```mermaid
sequenceDiagram
  actor U as Utilisateur
  participant B as Navigateur
  participant S as Spring Security
  participant A as AuthentificationManager
  participant D as EtudiantRepository
  U->>B: ouvrir /api/csrf
  B->>S: jeton CSRF et session
  U->>B: POST /api/auth/login
  B->>S: session + X-CSRF-TOKEN
  S->>A: vérifier email et mot de passe
  A->>D: charger hash BCrypt et rôle
  S-->>B: session authentifiée
  B->>S: route protégée
  S-->>B: autoriser ou 401/403
```
