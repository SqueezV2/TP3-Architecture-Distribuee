package org.example;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Verrouillage à deux phases (2PL) ===");
        Simulation2PL.main(args);
        System.out.println("\n=== Consensus à cinq nœuds ===");
        SimulationConsensus.main(args);
    }
}
