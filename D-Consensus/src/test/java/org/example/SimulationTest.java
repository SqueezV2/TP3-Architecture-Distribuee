package org.example;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimulationTest {
    @Test
    void deuxTransactionsIncrementeDeuxFois() throws InterruptedException {
        assertEquals(2, Simulation2PL.simuler());
    }

    private List<NoeudConsensus> groupe(boolean voteDecisif) {
        return List.of(
                new NoeudConsensus(0, () -> fail("Le leader a déjà voté")),
                new NoeudConsensus(1, () -> true),
                new NoeudConsensus(2, () -> voteDecisif),
                new NoeudConsensus(3, () -> false),
                new NoeudConsensus(4, () -> false));
    }

    @Test
    void troisVotesEngagentTousLesNoeuds() throws Exception {
        var noeuds = groupe(true);
        SimulationConsensus.simuler(noeuds, 42);
        noeuds.forEach(n -> assertEquals(42, n.getValeurChoisie()));
    }

    @Test
    void deuxVotesNeSuffisentPas() throws Exception {
        var noeuds = groupe(false);
        SimulationConsensus.simuler(noeuds, 42);
        noeuds.forEach(n -> assertNull(n.getValeurChoisie()));
    }
}
