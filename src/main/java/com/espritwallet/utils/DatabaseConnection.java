package com.espritwallet.utils;

import java.sql.*;

/**
 * DatabaseConnection – Centralized JDBC connection manager for XAMPP MySQL.
 * Singleton pattern with auto-reconnect.
 * All modules share this single connection class.
 */
public class DatabaseConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/esprit_wallet?useSSL=false&serverTimezone=Africa/Tunis&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    private static DatabaseConnection instance;
    private Connection connection;

    private DatabaseConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            this.connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("[DatabaseConnection] Connected to esprit_wallet");
        } catch (ClassNotFoundException e) {
            System.err.println("[DatabaseConnection] MySQL JDBC Driver not found!");
            e.printStackTrace();
        } catch (SQLException e) {
            System.err.println("[DatabaseConnection] Failed to connect: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /**
     * Returns a NEW connection each call.
     * DAOs use try-with-resources, so each call must get its own connection
     * to avoid closing a shared singleton connection.
     */
    public Connection getConnection() {
        try {
            return DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException e) {
            System.err.println("[DatabaseConnection] Connection failed: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Static convenience method – returns a new connection each call.
     * The caller must close the connection when done.
     */
    public static Connection getNewConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DatabaseConnection] Connection closed");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
