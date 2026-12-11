# Comptes de démonstration — AtelierCampus Partie 3

Tous les comptes sont fictifs et réservés à la démonstration locale. Les mots de
passe sont hachés avec **BCrypt (coût 12)** dans la table `etudiants`.

| Rôle | Nom | Email | Mot de passe |
|---|---|---|---|
| Étudiant | Ahmed Ben Ali | `ahmed@gmail.com` | `Etudiant2026!` |
| Étudiant | Mohamed Trabelsi | `mohamed@gmail.com` | `Etudiant2026!` |
| Étudiant | Sami Mansour | `sami@gmail.com` | `Etudiant2026!` |
| Étudiant | Youssef Amri | `youssef@gmail.com` | `Etudiant2026!` |
| Étudiant | Karim Saidi | `karim@gmail.com` | `Etudiant2026!` |
| Gestionnaire | Gestionnaire AtelierCampus | `gestionnaire@ateliercampus.tn` | `Gestionnaire2026!` |

## État initial des inscriptions

| Étudiant | Atelier | Statut |
|---|---|---|
| Ahmed Ben Ali | Cryptographie Appliquée et Blockchain | CONFIRMEE |
| Mohamed Trabelsi | Cryptographie Appliquée et Blockchain | CONFIRMEE |
| Sami Mansour | Cryptographie Appliquée et Blockchain | CONFIRMEE |
| Karim Saidi | Analyse Forensique et Réponse à Incident | CONFIRMEE |
| Youssef Amri | Sécurité Web et OWASP Top 10 | ANNULEE |

L’atelier de cryptographie est donc complet (3/3). L’atelier web peut être
réactivé par Youssef, ce qui démontre la réutilisation du même enregistrement.

## Remarque de sécurité

Ces identifiants sont publics et ne doivent jamais être réutilisés dans un
environnement réel. En production, les comptes seraient créés par un
administrateur, les mots de passe imposés ou renouvelés, et le jeu de
démonstration désactivé.
