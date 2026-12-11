-- =====================================================================
-- AtelierCampus — Partie 3 — jeu de démonstration
-- Mots de passe : BCrypt coût 12.
--   étudiants     : Etudiant2026!
--   gestionnaire  : Gestionnaire2026!
-- Les dates sont relatives à l'exécution du script afin que le catalogue
-- conserve deux ateliers futurs, un complet et un atelier passé.
-- =====================================================================

INSERT INTO etudiants (id, nom, email, mot_de_passe, role) VALUES
 (1, 'Ahmed Ben Ali', 'ahmed@gmail.com',
  '$2a$12$A/b5avADy.SVZcJAv5Rgnue1oYwM/hQDqeftxEYvu1ke3FwqzuYli', 'ETUDIANT'),
 (2, 'Mohamed Trabelsi', 'mohamed@gmail.com',
  '$2a$12$crjItiTeyPG9oL2k48HAvuGwlXEnGkbPIHHHH/mZbWBphIiz6yzzW', 'ETUDIANT'),
 (3, 'Sami Mansour', 'sami@gmail.com',
  '$2a$12$T8w7bi3pSA/RL7rmowxv3eNPspVchzti.KQig.exngrxtKs.f3pJ.', 'ETUDIANT'),
 (4, 'Youssef Amri', 'youssef@gmail.com',
  '$2a$12$CLk5sTZ.TQD8R.jtr7032eyoA2L/wPJMqcSAoGwd2SfkPQWnawIZS', 'ETUDIANT'),
 (5, 'Karim Saidi', 'karim@gmail.com',
  '$2a$12$fYXGAzGzVLJcwSAu8ZCLv.qDP1htzHg4Vv9ILmO6A1CUNdXy/gY1m', 'ETUDIANT'),
 (6, 'Gestionnaire AtelierCampus', 'gestionnaire@ateliercampus.tn',
  '$2a$12$90T2mTQZCx441c/oHPBbx.vZrNJ5Eda6o/P3NXwJ8N9VpfmZYdYRm', 'GESTIONNAIRE');

INSERT INTO ateliers (id, titre, description, date_heure, capacite, animateur, salle, niveau) VALUES
 (1, 'Sécurité Web et OWASP Top 10',
  'Vulnérabilités web, XSS, CSRF, injections et méthodes de protection. Atelier disponible.',
  DATEADD('HOUR', 14, DATEADD('DAY', 3, CURRENT_DATE)), 20,
  'Équipe sécurité', 'Salle A', 'Intermédiaire'),
 (2, 'Analyse Forensique et Réponse à Incident',
  'Acquisition de preuves numériques, investigation et gestion de crise. Une place est déjà occupée.',
  DATEADD('HOUR', 9, DATEADD('DAY', 6, CURRENT_DATE)), 15,
  'Équipe SOC', 'Salle B', 'Avancé'),
 (3, 'Cryptographie Appliquée et Blockchain',
  'Primitives cryptographiques, TLS et gestion des clés. Atelier volontairement complet.',
  DATEADD('HOUR', 15, DATEADD('DAY', 9, CURRENT_DATE)), 3,
  'Équipe crypto', 'Salle C', 'Avancé'),
 (4, 'Audit de Sécurité Réseau et Pentesting',
  'Reconnaissance réseau et tests d''intrusion contrôlés. Atelier déjà commencé (archive).',
  DATEADD('HOUR', 10, DATEADD('DAY', -2, CURRENT_DATE)), 12,
  'Équipe campus', 'Salle D', 'Débutant');

INSERT INTO inscriptions (id, etudiant_id, atelier_id, date_inscription, statut) VALUES
 (1, 1, 3, DATEADD('HOUR', -24, CURRENT_TIMESTAMP), 'CONFIRMEE'),
 (2, 2, 3, DATEADD('HOUR', -24, CURRENT_TIMESTAMP), 'CONFIRMEE'),
 (3, 3, 3, DATEADD('HOUR', -24, CURRENT_TIMESTAMP), 'CONFIRMEE'),
 (4, 5, 2, DATEADD('HOUR', -6, CURRENT_TIMESTAMP), 'CONFIRMEE'),
 (5, 4, 1, DATEADD('HOUR', -12, CURRENT_TIMESTAMP), 'ANNULEE');
