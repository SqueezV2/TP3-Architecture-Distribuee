# TP3 · Partie D — Cohérence et consensus

Les deux simulations des pages 52 à 56 du cours s'exécutent dans une même JVM. Les threads représentent les participants et les messages circulent en mémoire.

## Lancement dans IntelliJ IDEA

Ouvrir le projet Maven avec le JDK 25 configuré dans le projet, puis exécuter `org.example.Main`. Pour observer une seule expérience, lancer `Simulation2PL` ou `SimulationConsensus` séparément.

Avec Maven et Java 25 dans le terminal, on peut aussi utiliser les commandes suivantes.

```powershell
mvn test
java -cp target/classes org.example.Main
```

## 1. Verrouillage à deux phases

T1 et T2 démarrent sur deux threads et partagent un compteur initialisé à 0. Chaque transaction acquiert le même verrou exclusif, simule 500 ms de travail et incrémente le compteur. Elle libère ensuite le verrou dans un bloc `finally` et termine sans demander de nouveau verrou.

Même si T2 démarre son travail en premier, la trace doit montrer une acquisition, une modification puis une libération avant l'acquisition suivante. Le verrou protège toute la transaction, y compris le délai. Le mot-clé `synchronized` de la ressource protège uniquement les appels à ses méthodes. Le programme attend la fin des deux threads avec `join()` avant de lire la valeur finale **2**.

## 2. Consensus majoritaire

Le nœud 0 propose un entier de 0 à 99 et vote pour sa proposition. Les quatre autres nœuds reçoivent le message `PROPOSE` et répondent chacun sur un thread distinct par `ACCEPT` ou `REJECT`. Le leader attend les réponses et compte les votes favorables.

| Votes favorables, leader inclus | Résultat |
| --- | --- |
| 1 ou 2 | Aucune valeur choisie |
| 3, 4 ou 5 | Le leader diffuse `DECIDE` aux cinq nœuds, y compris à ceux qui ont voté contre |

Les votes sont aléatoires. Un échec est donc un résultat prévu. Relancer la simulation démarre un nouveau tour avec de nouveaux nœuds. Les tests JUnit de `SimulationTest` imposent les votes pour reproduire les cas 2/5 et 3/5 avec la valeur 42 et vérifient aussi le compteur final.

Ce modèle pédagogique illustre la majorité stricte sur une proposition unique. Il suppose un leader fixe et des communications fiables. Il ne couvre ni les pannes, ni l'élection d'un leader, ni les garanties de Paxos ou Raft sur plusieurs tours.
