package distributed;

import java.sql.*;

public class DatabaseClient {
    private static final String URL_A = "jdbc:mysql://localhost:3306/tp3_replica_A?sslMode=REQUIRED&serverTimezone=UTC";
    private static final String URL_B = "jdbc:mysql://localhost:3306/tp3_replica_B?sslMode=REQUIRED&serverTimezone=UTC";
    private static final String USER = System.getenv().getOrDefault("TP3_DB_USER", "root");
    private static final String PASSWORD = System.getenv("TP3_DB_PASSWORD");

    public static Connection getConnectionA() throws SQLException {
        return DriverManager.getConnection(URL_A, USER, PASSWORD);
    }

    public static Connection getConnectionB() throws SQLException {
        return DriverManager.getConnection(URL_B, USER, PASSWORD);
    }

    public static void resetData() throws SQLException {
        try (Connection cA = getConnectionA(); Connection cB = getConnectionB()) {
            String sql = "UPDATE user_profile SET name='Alice', email='alice@mail.com', version=1 WHERE id=1";
            cA.createStatement().executeUpdate(sql);
            cB.createStatement().executeUpdate(sql);
        }
    }
}