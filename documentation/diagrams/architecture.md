# Diagrammes Partie 3

## Architecture en couches
```mermaid
flowchart TD
  UI[Frontend HTML CSS JavaScript] -->|HTTP JSON + cookie + CSRF| SEC[Spring Security]
  SEC --> API[ApiController REST]
  API --> DTO[DTO Request Response]
  API --> SVC[P3Service règles métier transactions]
  SVC --> REPO[Spring Data JPA repositories]
  REPO --> ORM[Hibernate]
  ORM --> DB[(H2 fichier Partie 3)]
```

## Modèle de classes
```mermaid
classDiagram
 class Etudiant {Long id; String nom; String email; String motDePasse; String role}
 class Atelier {Long id; String titre; String description; LocalDateTime dateHeure; int capacite}
 class Inscription {Long id; LocalDateTime dateInscription; Statut statut}
 class Statut {<<enumeration>> CONFIRMEE; ANNULEE}
 Etudiant "1" <-- "0..*" Inscription : etudiant
 Atelier "1" <-- "0..*" Inscription : atelier
 Inscription --> Statut
```

## Composants
```mermaid
flowchart LR
  Browser --> SecurityFilterChain
  SecurityFilterChain --> ApiController
  ApiController --> P3Service
  P3Service --> AtelierRepository
  P3Service --> EtudiantRepository
  P3Service --> InscriptionRepository
  AtelierRepository --> H2
  EtudiantRepository --> H2
  InscriptionRepository --> H2
```
