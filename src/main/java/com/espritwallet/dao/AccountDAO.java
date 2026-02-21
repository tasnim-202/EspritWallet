package com.espritwallet.dao;

import com.espritwallet.model.Account;
import com.espritwallet.utils.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * AccountDAO – CRUD for the 'accounts' table.
 */
public class AccountDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(Account account) {
        String sql = "INSERT INTO accounts (account_number, balance, account_type, status, id_user) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, account.getAccountNumber());
            ps.setBigDecimal(2, account.getBalance());
            ps.setString(3, account.getAccountType());
            ps.setString(4, account.getStatus());
            ps.setInt(5, account.getUserId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Account> getByUser(int userId) {
        List<Account> accounts = new ArrayList<>();
        String sql = "SELECT * FROM accounts WHERE id_user = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) accounts.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return accounts;
    }

    public List<Account> getAllAccounts() {
        List<Account> accounts = new ArrayList<>();
        String sql = "SELECT * FROM accounts ORDER BY id_account";
        try (Connection conn = getConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) accounts.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return accounts;
    }

    public boolean update(Account account) {
        String sql = "UPDATE accounts SET balance = ?, account_type = ?, status = ? "
                   + "WHERE id_account = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setBigDecimal(1, account.getBalance());
            ps.setString(2, account.getAccountType());
            ps.setString(3, account.getStatus());
            ps.setInt(4, account.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean delete(int accountId) {
        String sql = "DELETE FROM accounts WHERE id_account = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, accountId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public BigDecimal getTotalBalance(int userId) {
        String sql = "SELECT COALESCE(SUM(balance), 0) FROM accounts WHERE id_user = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getBigDecimal(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return BigDecimal.ZERO;
    }

    public boolean addBalance(int userId, BigDecimal amount) {
        // Adds to the first account found for the user
        String sql = "UPDATE accounts SET balance = balance + ? WHERE id_user = ? LIMIT 1";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, amount);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean deductBalance(int userId, BigDecimal amount) {
        // Deducts from the first account found for the user
        String sql = "UPDATE accounts SET balance = balance - ? WHERE id_user = ? LIMIT 1";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, amount);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public String generateAccountNumber() {
        String sql = "SELECT account_number FROM accounts ORDER BY id_account DESC LIMIT 1";
        try (Connection conn = getConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            if (rs.next()) {
                String last = rs.getString(1);
                int num = Integer.parseInt(last.replaceAll("\\D+", "")) + 1;
                return "EW-" + String.format("%08d", num);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "EW-" + String.format("%08d", 1);
    }

    private Account mapRow(ResultSet rs) throws SQLException {
        Account a = new Account();
        a.setId(rs.getInt("id_account"));
        a.setAccountNumber(rs.getString("account_number"));
        a.setBalance(rs.getBigDecimal("balance"));
        a.setAccountType(rs.getString("account_type"));
        a.setStatus(rs.getString("status"));
        a.setUserId(rs.getInt("id_user"));
        return a;
    }
}
