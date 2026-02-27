package com.espritwallet.service;

import com.espritwallet.utils.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * StatisticsService – Provides analytics data for the Admin Dashboard charts.
 * All queries use PreparedStatement for security and try-with-resources for
 * proper resource management. Data comes from the esprit_wallet MySQL database.
 */
public class StatisticsService {

    // ── 1. Total Users ──────────────────────────────────────────
    /**
     * Returns the total number of registered users.
     * SQL: SELECT COUNT(*) FROM users
     */
    public static int getTotalUsers() {
        String sql = "SELECT COUNT(*) AS total FROM users";
        try (Connection conn = DatabaseConnection.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt("total");
        } catch (SQLException e) {
            System.err.println("[StatisticsService] getTotalUsers error: " + e.getMessage());
        }
        return 0;
    }

    // ── 2. Active vs Inactive (Suspended) Users ─────────────────
    /**
     * Returns a map of account_status -> count.
     * Example: { "ACTIVE": 10, "SUSPENDED": 3 }
     */
    public static Map<String, Number> getUserStatusCounts() {
        Map<String, Number> result = new LinkedHashMap<>();
        String sql = "SELECT account_status, COUNT(*) AS cnt FROM users GROUP BY account_status";
        try (Connection conn = DatabaseConnection.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("account_status"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            System.err.println("[StatisticsService] getUserStatusCounts error: " + e.getMessage());
        }
        return result;
    }

    // ── 3. New Users Per Month ──────────────────────────────────
    /**
     * Returns a map of month name -> new user count for the current year.
     * Example: { "Jan": 5, "Feb": 8, "Mar": 3, ... }
     */
    public static Map<String, Number> getNewUsersPerMonth() {
        Map<String, Number> result = new LinkedHashMap<>();
        String sql = "SELECT MONTH(created_at) AS m, COUNT(*) AS cnt " +
                     "FROM users " +
                     "WHERE YEAR(created_at) = YEAR(CURDATE()) " +
                     "GROUP BY m ORDER BY m";
        try (Connection conn = DatabaseConnection.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String monthName = monthNumberToName(rs.getInt("m"));
                result.put(monthName, rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            System.err.println("[StatisticsService] getNewUsersPerMonth error: " + e.getMessage());
        }
        return result;
    }

    // ── 4. Account Type Distribution ────────────────────────────
    /**
     * Returns a map of account_type -> count from the accounts table.
     * Example: { "Épargne": 2, "Courant": 2 }
     */
    public static Map<String, Number> getAccountTypeDistribution() {
        Map<String, Number> result = new LinkedHashMap<>();
        String sql = "SELECT account_type, COUNT(*) AS cnt FROM accounts GROUP BY account_type";
        try (Connection conn = DatabaseConnection.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("account_type"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            System.err.println("[StatisticsService] getAccountTypeDistribution error: " + e.getMessage());
        }
        return result;
    }

    // ── 5. Transactions Per Month ───────────────────────────────
    /**
     * Returns a map of month name -> transaction count from money_transactions.
     * Example: { "Jan": 15, "Feb": 22, ... }
     */
    public static Map<String, Number> getTransactionsPerMonth() {
        Map<String, Number> result = new LinkedHashMap<>();
        String sql = "SELECT MONTH(created_at) AS m, COUNT(*) AS cnt " +
                     "FROM money_transactions " +
                     "WHERE YEAR(created_at) = YEAR(CURDATE()) " +
                     "GROUP BY m ORDER BY m";
        try (Connection conn = DatabaseConnection.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String monthName = monthNumberToName(rs.getInt("m"));
                result.put(monthName, rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            System.err.println("[StatisticsService] getTransactionsPerMonth error: " + e.getMessage());
        }
        return result;
    }

    // ── 6. Top 5 Users by Balance ───────────────────────────────
    /**
     * Returns a map of "FirstName LastName" -> balance for the top 5.
     * Example: { "Admin ESPRIT": 1000000.0, "Sarra Trabelsi": 3200.50, ... }
     */
    public static Map<String, Number> getTop5UsersByBalance() {
        Map<String, Number> result = new LinkedHashMap<>();
        String sql = "SELECT CONCAT(first_name, ' ', last_name) AS full_name, balance " +
                     "FROM users ORDER BY balance DESC LIMIT 5";
        try (Connection conn = DatabaseConnection.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("full_name"), rs.getDouble("balance"));
            }
        } catch (SQLException e) {
            System.err.println("[StatisticsService] getTop5UsersByBalance error: " + e.getMessage());
        }
        return result;
    }

    // ── 7. Count of Active Users Only ───────────────────────────
    /**
     * Returns the count of users with account_status = 'ACTIVE'.
     */
    public static int getActiveUsersCount() {
        String sql = "SELECT COUNT(*) AS cnt FROM users WHERE account_status = 'ACTIVE'";
        try (Connection conn = DatabaseConnection.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt("cnt");
        } catch (SQLException e) {
            System.err.println("[StatisticsService] getActiveUsersCount error: " + e.getMessage());
        }
        return 0;
    }

    // ── Helper: Convert month number (1-12) to French name ──────
    private static String monthNumberToName(int month) {
        switch (month) {
            case 1:  return "Jan";
            case 2:  return "Fév";
            case 3:  return "Mar";
            case 4:  return "Avr";
            case 5:  return "Mai";
            case 6:  return "Jun";
            case 7:  return "Jul";
            case 8:  return "Aoû";
            case 9:  return "Sep";
            case 10: return "Oct";
            case 11: return "Nov";
            case 12: return "Déc";
            default: return "?";
        }
    }
}
