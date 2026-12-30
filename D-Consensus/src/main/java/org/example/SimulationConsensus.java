package org.example;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.example.Message.Type.*;

public class SimulationConsensus {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        List<NoeudConsensus> noeuds = new ArrayList<>();
        for (int id = 0; id < 5; id++) {
            noeuds.add(new NoeudConsensus(id, () -> ThreadLocalRandom.current().nextBoolean()));
        }
        simuler(noeuds, ThreadLocalRandom.current().nextInt(100));
    }

    // Un seul tour. Le premier nœud joue le rôle du leader sur le thread principal.
    static void simuler(List<NoeudConsensus> noeuds, int valeur)
            throws InterruptedException, ExecutionException {
        NoeudConsensus leader = noeuds.getFirst();
        Message proposition = leader.proposer(valeur);
        int votes = 1; // Le leader compte une seule fois.
        try (var executant = Executors.newThreadPerTaskExecutor(Thread.ofPlatform().factory())) {
            List<Future<Message>> reponses = new ArrayList<>();
            for (NoeudConsensus autre : noeuds.subList(1, noeuds.size())) {
                reponses.add(executant.submit(() -> autre.voter(proposition)));
            }
            for (Future<Message> reponse : reponses) {
                if (reponse.get().type() == ACCEPT) {
                    votes++;
                }
            }
        }

        System.out.printf("Votes favorables = %d/%d%n", votes, noeuds.size());
        if (votes <= noeuds.size() / 2) {
            System.out.println("Consensus échoué. Aucune valeur choisie.");
            return;
        }

        Message decision = new Message(DECIDE, valeur, proposition.emetteur());
        for (NoeudConsensus noeud : noeuds) {
            noeud.appliquer(decision);
        }
        System.out.println("CONSENSUS atteint sur la valeur " + valeur + " pour tous les nœuds.");
    }
}
