package distributed;

import java.sql.*;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;

public class ReplicaServer {
    private final String serverName;
    private final boolean isServerA;
    private int lamportClock = 0;

    public ReplicaServer(String serverName, boolean isServerA) {
        this.serverName = serverName;
        this.isServerA = isServerA;
    }

    private Connection getConnection() throws SQLException {
        return isServerA ? DatabaseClient.getConnectionA() : DatabaseClient.getConnectionB();
    }

    // --- Horloge logique de Lamport (3.3) ---
    public synchronized int incrementClock() {
        return ++lamportClock;
    }

    public synchronized void receiveEvent(int remoteClock) {
        lamportClock = Math.max(lamportClock, remoteClock) + 1;
    }

    public synchronized int getClock() {
        return lamportClock;
    }

    // --- Écriture simple (3.1, 3.2, 3.4, 3.5) ---
    public int updateEmail(String newEmail) throws SQLException {
        int ts = incrementClock();
        writeEmail(newEmail, ts);
        return ts;
    }

    public void applyEvent(int timestamp, String email) throws SQLException {
        receiveEvent(timestamp);
        writeEmail(email, getClock());
    }

    private void writeEmail(String newEmail, int ts) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement st = conn.prepareStatement(
                     "UPDATE user_profile SET email = ?, version = version + 1 WHERE id = 1")) {
            st.setString(1, newEmail);
            st.executeUpdate();
            System.out.printf("[%s | Lamport=%d] UPDATE -> email='%s'%n", serverName, ts, newEmail);
        }
    }

    // 3.6 : même lecture-modification-écriture dans les deux expériences.
    public int updateFromRead(String email, boolean lock, CyclicBarrier reads) throws Exception {
        String select = "SELECT version FROM user_profile WHERE id = 1" + (lock ? " FOR UPDATE" : "");
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                int version;
                try (PreparedStatement st = conn.prepareStatement(select);
                     ResultSet rs = st.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Profil 1 introuvable");
                    version = rs.getInt("version");
                }
                System.out.printf("[%s] %s lit v%d pour %s%n", Thread.currentThread().getName(),
                        lock ? "Verrou acquis, le thread" : "Le thread", version, email);

                // Sans verrou, forcer les deux lectures avant la première écriture.
                // Avec FOR UPDATE, le deuxième lecteur doit attendre le commit.
                if (!lock) reads.await(5, TimeUnit.SECONDS);
                else Thread.sleep(500);

                try (PreparedStatement st = conn.prepareStatement(
                        "UPDATE user_profile SET email = ?, version = ? WHERE id = 1")) {
                    st.setString(1, email);
                    st.setInt(2, version + 1);
                    st.executeUpdate();
                }
                conn.commit();
                System.out.printf("Commit de %s en v%d%n", email, version + 1);
                return version + 1;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // --- Lecture ---
    public String readEmail() throws SQLException {
        try (Connection conn = getConnection();
             ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM user_profile WHERE id = 1")) {
            if (rs.next()) {
                String info = String.format("email='%s' (v%d)", rs.getString("email"), rs.getInt("version"));
                System.out.printf("[%s | Lamport=%d] READ -> %s%n", serverName, getClock(), info);
                return rs.getString("email");
            }
        }
        return null;
    }
}