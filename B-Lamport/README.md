# Partie B — Exclusion mutuelle de Lamport

Le fichier LamportDistributedMutex.java conserve la version initiale du sujet pour comparaison. **Lancer LamportDistributedMutexV2** pour vérifier la correction.

~~~sh
javac -encoding UTF-8 -d out src/*.java
java -cp out LamportDistributedMutexV2
~~~

| Question | Vérification |
| --- | --- |
| 1 | Régler PROBA_PERTE à 0.2 et PROBA_PANNE à 0.0. Une réponse perdue peut bloquer une demande. |
| 2 | Régler PROBA_PERTE à 0.0 et PROBA_PANNE à 0.5. Le simulateur signale les pannes entre deux demandes. |
| 3 | Lire la moyenne des temps d’attente des entrées réussies dans les statistiques finales. |
| 4 | Exécuter la commande ci-dessous depuis ce dossier. |
| 5 | Consulter le tableau du rapport remis séparément, page 8. |

Recompiler après chaque modification des constantes. Les valeurs par défaut sont 0 % de pertes et 15 % de pannes par tour. Les résultats varient selon les délais et les pannes.

~~~sh
java -cp out GrapheQ4
~~~

Le programme régénère [le CSV](Q4-Lamport.csv) et [le graphe](Q4-Lamport.png) en réalisant une entrée par processus sans perte ni panne. Un tour complet nécessite 3N(N − 1) messages.
