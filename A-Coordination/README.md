# Partie A — Coordination de trois processus

Depuis ce dossier, exécuter les commandes suivantes avec Java 25.

~~~sh
javac -encoding UTF-8 -d out src/LamportExclusion.java
java -cp out LamportExclusion
~~~

Cette première simulation reprend le programme du sujet. Elle montre pourquoi la réception de toutes les réponses ne suffit pas. Deux entrées peuvent se suivre sans sortie intermédiaire. Si une demande reste bloquée, arrêter le programme avec Ctrl+C.

La [version corrigée](../B-Lamport/src/LamportDistributedMutexV2.java) utilise une file triée par date logique puis par identifiant et attend que la requête locale soit en tête.
