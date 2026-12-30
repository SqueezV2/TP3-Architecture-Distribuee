# Partie C — Cohérence entre deux répliques MySQL

## Installation

1. Démarrer MySQL 8 sur localhost, port 3306, avec TLS activé.
2. Exécuter [init_db.sql](src/main/resources/init_db.sql) une seule fois dans MySQL Workbench sur une instance de test. Les bases tp3_replica_A et tp3_replica_B doivent être nouvelles et réservées au TP. Elles correspondent à replica_A et replica_B dans le rapport.
3. Ouvrir le pom.xml dans IntelliJ avec le JDK 25 et charger les dépendances Maven.
4. Dans la configuration de lancement de distributed.MainSimulation, définir les variables d’environnement TP3_DB_USER et TP3_DB_PASSWORD avec les identifiants locaux. Le compte doit pouvoir lire et modifier les deux tables user_profile. Garder ces valeurs hors du dépôt.
5. Exécuter MainSimulation et choisir une expérience. Chaque essai réinitialise le profil de test dans les deux bases.

## Expériences

| Choix | Observation |
| --- | --- |
| 1 | Lecture obsolète sur B |
| 2 | Propagation de A vers B après cinq secondes |
| 3 | Écritures concurrentes puis rejeu par date logique et source |
| 4 | Effet de la latence sur quatre écritures rapides |
| 5 | Partition et reconnexion avec priorité à A |
| 6 | Comparaison des versions sans verrou puis avec SELECT … FOR UPDATE |
| 7 | Délai de convergence avec une synchronisation toutes les trois secondes |
| 0 | Quitter |

Pour vérifier la compilation indépendamment du serveur MySQL, exécuter `mvn compile` depuis ce dossier.
