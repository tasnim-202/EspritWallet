package com.espritwallet.service;

import com.espritwallet.model.Card;
import com.espritwallet.utils.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * CardService – Business logic for cards and money transactions.
 */
public class CardService {

    private static final DateTimeFormatter EXPIRY_FMT = DateTimeFormatter.ofPattern("MM/yy");

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public List<Card> getUserCards(Long userId) {
        List<Card> cards = new ArrayList<>();
        String sql = "SELECT id, user_id, card_number, card_type, secret_code, status, expires_at, limit_amount, balance, label "
                   + "FROM cards WHERE user_id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cards.add(mapCard(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return cards;
    }

    public void updateCardStatus(Card card, String newStatus) {
        if (card == null) return;
        String sql = "UPDATE cards SET status = ? WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setLong(2, card.getId());
            ps.executeUpdate();
            card.setStatus(newStatus);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void unblockCard(Card card) {
        updateCardStatus(card, "ACTIVE");
    }

    public void removeCard(Card card) {
        if (card == null) return;
        String sql = "DELETE FROM cards WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, card.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public Card requestCard(Long userId, String type, String label, BigDecimal limitAmount) {
        String cardNumber = generateDummyCardNumber();
        String secretCode = generateSecretCode();
        LocalDate expires = LocalDate.now().plusYears(3);
        String expiryDisplay = EXPIRY_FMT.format(expires);

        String sql = "INSERT INTO cards (user_id, card_number, card_type, secret_code, status, expires_at, limit_amount, balance, label) "
                   + "VALUES (?, ?, ?, ?, 'ACTIVE', ?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, cardNumber);
            ps.setString(3, type.toUpperCase().contains("MASTERCARD") ? "MASTERCARD" : "VISA");
            ps.setString(4, secretCode);
            ps.setTimestamp(5, java.sql.Timestamp.valueOf(expires.atStartOfDay()));
            ps.setBigDecimal(6, limitAmount);
            ps.setBigDecimal(7, limitAmount);
            ps.setString(8, label);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    return new Card(id, userId, cardNumber, type, "ACTIVE", secretCode, expiryDisplay, limitAmount, limitAmount, label);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void saveTransaction(Card fromCard, String toCardNumber, BigDecimal amount) {
        if (fromCard == null) return;
        String sqlTx = "INSERT INTO money_transactions (from_card_id, to_card_number, amount_dt, status, description) "
                     + "VALUES (?, ?, ?, 'SUCCESS', ?)";
        String sqlUpdateFrom = "UPDATE cards SET balance = balance - ? WHERE id = ?";
        String sqlUpdateTo = "UPDATE cards SET balance = balance + ? WHERE card_number = ?";

        try (Connection conn = getConn()) {
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdateFrom)) {
                ps.setBigDecimal(1, amount);
                ps.setLong(2, fromCard.getId());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdateTo)) {
                ps.setBigDecimal(1, amount);
                ps.setString(2, toCardNumber);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlTx)) {
                ps.setLong(1, fromCard.getId());
                ps.setString(2, toCardNumber);
                ps.setBigDecimal(3, amount);
                ps.setString(4, "Transfert d'argent");
                ps.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<String> loadHistoryForCard(Card card) {
        List<String> history = new ArrayList<>();
        if (card == null) return history;

        String sqlOut = "SELECT amount_dt, to_card_number FROM money_transactions WHERE from_card_id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sqlOut)) {
            ps.setLong(1, card.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal amount = rs.getBigDecimal("amount_dt");
                    String toNumber = rs.getString("to_card_number");
                    history.add("Envoyé " + amount + " DT vers " + toNumber);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        String sqlIn = "SELECT t.amount_dt, c.card_number AS from_number "
                     + "FROM money_transactions t "
                     + "JOIN cards c ON t.from_card_id = c.id "
                     + "WHERE t.to_card_number = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sqlIn)) {
            ps.setString(1, card.getCardNumber());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal amount = rs.getBigDecimal("amount_dt");
                    String fromNumber = rs.getString("from_number");
                    history.add("Reçu " + amount + " DT de " + fromNumber);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return history;
    }

    public Card reloadCardById(long id) {
        String sql = "SELECT id, user_id, card_number, card_type, secret_code, status, expires_at, limit_amount, balance, label "
                   + "FROM cards WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapCard(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private Card mapCard(ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");
        Long userId = rs.getLong("user_id");
        String number = rs.getString("card_number");
        String type = rs.getString("card_type");
        String secret = rs.getString("secret_code");
        String status = rs.getString("status");
        LocalDate expires = rs.getTimestamp("expires_at").toLocalDateTime().toLocalDate();
        String expiryDisplay = EXPIRY_FMT.format(expires);
        BigDecimal limit = rs.getBigDecimal("limit_amount");
        BigDecimal balance = rs.getBigDecimal("balance");
        String label = rs.getString("label");
        return new Card(id, userId, number, type, status, secret, expiryDisplay, limit, balance, label);
    }

    private String generateDummyCardNumber() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) sb.append(random.nextInt(10));
        return sb.toString();
    }

    private String generateSecretCode() {
        return String.valueOf(1000 + new Random().nextInt(9000));
    }
}
