# Migration base de données

La base Partie 3 est stockée dans `./database/ateliercampus-p3` (chemin relatif au répertoire courant), configurable par `ATELIERCAMPUS_JDBC_URL`. Elle est séparée du schéma H2/JDBC de Partie 2 pour préserver les données précédentes. Hibernate crée ou met à jour les tables à partir des entités (`spring.jpa.hibernate.ddl-auto=update`). `SeedData` ajoute cinq comptes étudiants, un gestionnaire, quatre ateliers et quatre inscriptions de démonstration lorsque leurs tables respectives sont vides. Pour une base existante, les lignes déjà présentes ne sont pas remplacées.

L'application ne migre pas automatiquement les enregistrements historiques JDBC: ils dépendent du schéma et des fichiers H2 Partie 2. Une migration des données utilisateur entre les deux fichiers nécessite une exportation/importation contrôlée; la base de démonstration Partie 3 permet de garder la Partie 2 intacte.
