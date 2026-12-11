# Architecture Partie 3

Spring Boot 3 avec Java 17 porte le serveur HTTP et l'API REST. Le frontend statique de `src/main/resources/static` appelle les mêmes endpoints que les clients externes. Les contrôleurs REST traduisent HTTP en appels de `P3Service`; le service contient les règles métier et les transactions; les repositories Spring Data JPA exécutent JPQL/Hibernate sur H2 fichier. Les DTO isolent le JSON des entités.

Spring Security authentifie les comptes stockés sous BCrypt, conserve le contexte en session HTTP, distingue `ETUDIANT` et `GESTIONNAIRE`, impose CSRF avec le header `X-CSRF-TOKEN` et interdit l'accès aux opérations privées sans le rôle attendu. Les inscriptions verrouillent la ligne atelier avec un verrou pessimiste transactionnel puis vérifient l'unicité étudiant-atelier et la capacité.

Le projet garde les sources Servlet/JDBC historiques afin de préserver les parties antérieures; seul le point d'entrée Spring Boot est lancé par le nouveau livrable.
