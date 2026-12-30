package distributed;

import java.util.*;
import java.util.concurrent.*;

public class MainSimulation {

    private record UpdateEvent(int timestamp, String source, String email) {}

    private static <T> List<T> runTogether(Callable<T> first, Callable<T> second) throws Exception {
        ExecutorService workers = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);
        try {
            List<Future<T>> results = workers.invokeAll(List.of(
                    () -> { start.await(); return first.call(); },
                    () -> { start.await(); return second.call(); }
            ));
            return List.of(results.get(0).get(), results.get(1).get());
        } finally {
            workers.shutdownNow();
        }
    }

    private static void simulateOrdering(ReplicaServer a, ReplicaServer b) throws Exception {
        System.out.println("--- 3.3 Écritures concurrentes sur A et B ---");
        // Un événement local préalable sur B décale son horloge sans communication avec A.
        b.incrementClock();
        String emailA = "alice_A@mail.com";
        String emailB = "alice_B@mail.com";
        List<UpdateEvent> events = runTogether(
                () -> new UpdateEvent(a.updateEmail(emailA), "A", emailA),
                () -> new UpdateEvent(b.updateEmail(emailB), "B", emailB));

        System.out.println("Livraison sans tri : A applique A puis B, B applique B puis A.");
        UpdateEvent fromA = events.get(0);
        UpdateEvent fromB = events.get(1);
        a.applyEvent(fromB.timestamp(), fromB.email());
        b.applyEvent(fromA.timestamp(), fromA.email());
        System.out.println("Divergence malgré des versions identiques :");
        a.readEmail();
        b.readEmail();

        System.out.println("Rejeu depuis le même état initial, par (Lamport, source).");
        DatabaseClient.resetData();
        List<UpdateEvent> buffer = new ArrayList<>(List.of(fromB, fromA));
        buffer.sort(Comparator.comparingInt(UpdateEvent::timestamp).thenComparing(UpdateEvent::source));
        for (UpdateEvent event : buffer) {
            System.out.printf("Événement (%d, %s)%n", event.timestamp(), event.source());
            a.applyEvent(event.timestamp(), event.email());
            b.applyEvent(event.timestamp(), event.email());
        }
        System.out.println("Après correction :");
        a.readEmail();
        b.readEmail();
    }

    private static void simulatePartition(ReplicaServer a, ReplicaServer b) throws Exception {
        System.out.println("--- 3.5 Partition réseau ---");
        UpdatePropagator prop = new UpdatePropagator(a, b);
        prop.setIntervalMs(500);
        prop.setPartitioned(true);
        prop.start();
        try {
            for (int i = 1; i <= 2; i++) {
                a.updateEmail("partition_A_" + i + "@mail.com");
                b.updateEmail("partition_B_" + i + "@mail.com");
            }
            Thread.sleep(650); // Laisser passer une tentative de propagation bloquée.
            System.out.println("Pendant la coupure, chaque réplique a modifié le même profil :");
            String expected = a.readEmail();
            b.readEmail();
            prop.setPartitioned(false);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            do {
                Thread.sleep(500);
                if (System.nanoTime() >= deadline) {
                    throw new TimeoutException("Pas de convergence après reconnexion");
                }
            } while (!expected.equals(b.readEmail()));
        } finally {
            prop.stopPropagator();
            prop.join();
        }
        System.out.println("Après reconnexion, les écritures locales de B sont perdues :");
        a.readEmail();
        b.readEmail();
    }

    private static void simulateConflict(ReplicaServer server) throws Exception {
        System.out.println("--- 3.6 Sans verrou explicite, deux lectures de la même version ---");
        for (int trial = 1; trial <= 3; trial++) {
            if (trial > 1) DatabaseClient.resetData();
            System.out.println("Essai " + trial);
            CyclicBarrier reads = new CyclicBarrier(2);
            runTogether(() -> server.updateFromRead("email1@mail.com", false, reads),
                        () -> server.updateFromRead("email2@mail.com", false, reads));
            server.readEmail();
        }
        System.out.println("Les deux calculs partent de v1. Une incrémentation est perdue.");
        DatabaseClient.resetData();
        System.out.println("--- Avec SELECT ... FOR UPDATE ---");
        runTogether(() -> server.updateFromRead("email1@mail.com", true, null),
                    () -> server.updateFromRead("email2@mail.com", true, null));
        server.readEmail();
        System.out.println("Le verrou préserve les deux incrémentations. Le dernier email dépend de l’ordre d’accès.");
    }

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.println("\n================ TP3 - PARTIE C : COHÉRENCE ================");
            System.out.println("1. [3.1] Incohérence des répliques (Update A -> Read B immédiat)");
            System.out.println("2. [3.2] Propagation lente asynchrone (5 sec)");
            System.out.println("3. [3.3] Ordonnancement & Horloge de Lamport (Désordre corrigé)");
            System.out.println("4. [3.4] Latence réseau aléatoire & mises à jour rapides");
            System.out.println("5. [3.5] Partition réseau (Split-brain) et reconnexion");
            System.out.println("6. [3.6] Conflits d'écriture (Sans verrou vs Verrou SQL FOR UPDATE)");
            System.out.println("7. [3.7] Mesure du délai de convergence (Cohérence éventuelle)");
            System.out.println("0. Quitter");
            System.out.print("Choix : ");

            int choix = scanner.nextInt();
            if (choix == 0) break;

            DatabaseClient.resetData();
            ReplicaServer serverA = new ReplicaServer("Server A", true);
            ReplicaServer serverB = new ReplicaServer("Server B", false);

            switch (choix) {
                case 1 -> {
                    System.out.println("\n--- 3.1 Incohérence des répliques ---");
                    serverA.updateEmail("alice_new@mail.com");
                    serverB.readEmail(); // Lit encore alice@mail.com -> INCOHÉRENCE
                }
                case 2 -> {
                    System.out.println("\n--- 3.2 Propagation asynchrone (5s) ---");
                    UpdatePropagator prop = new UpdatePropagator(serverA, serverB);
                    prop.start();
                    serverA.updateEmail("alice_v2@mail.com");
                    serverB.readEmail(); // Avant propagation
                    System.out.println("Attente de 6 secondes...");
                    Thread.sleep(6000);
                    serverB.readEmail(); // Après propagation
                    prop.stopPropagator();
                    prop.join();
                }
                case 3 -> simulateOrdering(serverA, serverB);
                case 4 -> {
                    System.out.println("\n--- 3.4 Latence réseau variable ---");
                    UpdatePropagator prop = new UpdatePropagator(serverA, serverB);
                    prop.setRandomLatency(true);
                    prop.start();
                    for (int i = 1; i <= 4; i++) {
                        serverA.updateEmail("rapid_" + i + "@mail.com");
                        Thread.sleep(400);
                        serverB.readEmail();
                    }
                    Thread.sleep(3500);
                    prop.stopPropagator();
                    prop.join();
                }
                case 5 -> simulatePartition(serverA, serverB);
                case 6 -> simulateConflict(serverA);
                case 7 -> {
                    System.out.println("\n--- 3.7 Mesure du délai de convergence ---");
                    UpdatePropagator prop = new UpdatePropagator(serverA, serverB);
                    prop.setIntervalMs(3000);
                    prop.start();

                    String targetEmail = "converged@mail.com";
                    long startTime = System.currentTimeMillis();
                    serverA.updateEmail(targetEmail);

                    while (!targetEmail.equals(serverB.readEmail())) {
                        Thread.sleep(200);
                    }
                    long convergenceTime = System.currentTimeMillis() - startTime;
                    System.out.println(">>> Temps de convergence mesuré : " + convergenceTime + " ms");
                    prop.stopPropagator();
                    prop.join();
                }
            }
        }
        scanner.close();
    }
}