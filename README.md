# TP3 — Coordination et cohérence dans les systèmes distribués

**KOTO BERNARD VALISOA ORLANDO** · Architecture distribuée · 2026–2027

| Partie | Pages du rapport | Expérience et point d’entrée |
| --- | --- | --- |
| [A · Coordination](A-Coordination/) | 2–4 | Comparer LamportExclusion au protocole corrigé de la partie B |
| [B · Exclusion mutuelle](B-Lamport/) | 5–8 | Exécuter LamportDistributedMutexV2 puis GrapheQ4 |
| [C · Réplication MySQL](C-Coherence-MySQL/) | 9–14 | Lancer distributed.MainSimulation pour les sept expériences |
| [D · Verrouillage et consensus](D-Consensus/) | 15–16 | Exécuter org.example.Main et les trois tests JUnit |

La synthèse générale figure page 17. Chaque dossier contient les instructions de lancement. Les exemples ont été compilés avec le JDK 25. Les parties C et D utilisent Maven et seule la partie C nécessite MySQL.

## Vérification rapide de Lamport

Depuis la racine du dépôt, avec le JDK 25 dans le PATH, exécuter les commandes suivantes.

~~~sh
cd B-Lamport
javac -encoding UTF-8 -d out src/*.java
java -cp out LamportDistributedMutexV2
java -cp out GrapheQ4
~~~

La simulation affiche les entrées en section critique, les sorties et le nombre de chevauchements après 18 secondes. Le programme de mesure contrôle le nombre de messages et l’absence de chevauchement à chaque taille de réseau.

[Consulter les mesures au format CSV](B-Lamport/Q4-Lamport.csv)

![Messages échangés pour un tour par processus](B-Lamport/Q4-Lamport.png)
