package distributed;

import java.sql.*;
import java.util.Random;
import java.util.Objects;

public class UpdatePropagator extends Thread {
    private final ReplicaServer serverA;
    private final ReplicaServer serverB;
    private volatile boolean running = true;
    private volatile boolean partitioned = false; // Simulation partition réseau (3.5)
    private int intervalMs = 5000;
    private boolean randomLatency = false;
    private final Random random = new Random();

    public UpdatePropagator(ReplicaServer serverA, ReplicaServer serverB) {
        this.serverA = serverA;
        this.serverB = serverB;
    }

    public void setPartitioned(boolean partitioned) {
        this.partitioned = partitioned;
        System.out.println(partitioned
                ? ">>> [RÉSEAU] PARTITION ACTIVÉE : Propagation A -> B coupée !"
                : ">>> [RÉSEAU] CONNEXION RÉTABLIE : Reprise de la synchronisation...");
    }

    public void setIntervalMs(int intervalMs) {
        this.intervalMs = intervalMs;
    }

    public void setRandomLatency(boolean randomLatency) {
        this.randomLatency = randomLatency;
    }

    public void stopPropagator() {
        this.running = false;
        this.interrupt();
    }

    @Override
    public void run() {
        while (running) {
            try {
                int sleepTime = randomLatency ? random.nextInt(3000) : intervalMs;
                Thread.sleep(sleepTime);

                propagate();
            } catch (InterruptedException e) {
                if (!running) break;
            } catch (Exception e) {
                System.err.println("Erreur de propagation : " + e.getMessage());
            }
        }
    }

    public synchronized void propagate() throws SQLException {
        if (partitioned) {
            System.out.println(">>> Synchronisation bloquée par la partition.");
            return;
        }
        int clockA = serverA.incrementClock();
        try (Connection connA = DatabaseClient.getConnectionA();
             Connection connB = DatabaseClient.getConnectionB()) {

            ResultSet rsA = connA.createStatement().executeQuery("SELECT * FROM user_profile WHERE id = 1");
            ResultSet rsB = connB.createStatement().executeQuery("SELECT * FROM user_profile WHERE id = 1");

            if (rsA.next() && rsB.next()) {
                int verA = rsA.getInt("version");
                int verB = rsB.getInt("version");

                boolean different = !Objects.equals(rsA.getString("email"), rsB.getString("email"))
                        || !Objects.equals(rsA.getString("name"), rsB.getString("name"));
                if (verB > verA || (verB == verA && different)) {
                    System.out.printf(">>> Conflit A (v%d) / B (v%d). Priorité à A, source de réplication.%n",
                            verA, verB);
                }

                serverB.receiveEvent(clockA);
                PreparedStatement st = connB.prepareStatement(
                        "UPDATE user_profile SET name = ?, email = ?, version = ? WHERE id = 1");
                st.setString(1, rsA.getString("name"));
                st.setString(2, rsA.getString("email"));
                st.setInt(3, verA);
                st.executeUpdate();

                System.out.printf(">>> [PROPAGATION A -> B] Synchronisé : '%s' (v%d) | Lamport B=%d%n",
                        rsA.getString("email"), verA, serverB.getClock());
            }
        }
    }
}