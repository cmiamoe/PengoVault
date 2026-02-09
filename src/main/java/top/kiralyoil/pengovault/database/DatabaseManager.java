package top.kiralyoil.pengovault.database;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DatabaseManager {

    private Connection connection;
    private final String url;
    private final Logger logger;

    public DatabaseManager(File dataFolder, Logger logger) {
        this.logger = logger;
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        this.url = "jdbc:sqlite:" + new File(dataFolder, "pengovault.db").getAbsolutePath();
    }

    public void init() {
        try {
            connection = DriverManager.getConnection(url);
            // gracias marsalko david hasomnás a tanításért
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE IF NOT EXISTS player_data (" +
                        "uuid TEXT PRIMARY KEY, " +
                        "balance DOUBLE NOT NULL DEFAULT 100.0" +
                        ");");
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Nem sikerült az adatbázist beállítani", e);
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Nem sikerült bezárni az adatbázist", e);
        }
    }

    public double getBalance(UUID uuid) {
        String sql = "SELECT balance FROM player_data WHERE uuid = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, uuid.toString());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("balance");
                }
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Nem sikerült lekérni a " + uuid + " játékos egyenlegét", e);
        }
        // kijatszas ellen siman 0-at kuldunk vissza
        return 0.0;
    }

    public void setBalance(UUID uuid, double balance) {
        String sql = "INSERT INTO player_data(uuid, balance) VALUES(?, ?) " +
                     "ON CONFLICT(uuid) DO UPDATE SET balance = excluded.balance";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, uuid.toString());
            pstmt.setDouble(2, balance);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Nem sikerült beállítani a " + uuid + " játékos egyenlegét", e);
        }
    }

    public void addToBalance(UUID uuid, double amount) {
        setBalance(uuid, getBalance(uuid) + amount);
    }
    
    public void removeFromBalance(UUID uuid, double amount) {
        setBalance(uuid, getBalance(uuid) - amount);
    }
    
    public boolean hasAccount(UUID uuid) {
         String sql = "SELECT 1 FROM player_data WHERE uuid = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, uuid.toString());
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Nem sikerült lekérni a " + uuid + " játékos egyenlegét", e);
        }
        return false;
    }

    public void createAccount(UUID uuid) {
        if (!hasAccount(uuid)) {
            setBalance(uuid, 100.0);
        }
    }

    public Map<String, Double> getTopAccounts(int limit) {
        Map<String, Double> top = new LinkedHashMap<>();
        String sql = "SELECT uuid, balance FROM player_data ORDER BY balance DESC LIMIT ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, limit);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    top.put(rs.getString("uuid"), rs.getDouble("balance"));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Nem sikerült lekérni a top játékosokat", e);
        }
        return top;
    }
}
