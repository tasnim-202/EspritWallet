package com.espritwallet.dao;

import com.espritwallet.model.OtpCode;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;

/**
 * OtpDAO – Data access for the 'otp_codes' table.
 */
public class OtpDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean save(OtpCode otp) {
        String sql = "INSERT INTO otp_codes (id_user, code, purpose, expires_at, is_used) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, otp.getUserId());
            ps.setString(2, otp.getCode());
            ps.setString(3, otp.getPurpose());
            ps.setTimestamp(4, Timestamp.valueOf(otp.getExpiresAt()));
            ps.setBoolean(5, otp.isUsed());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public OtpCode verify(int userId, String code, String purpose) {
        String sql = "SELECT * FROM otp_codes WHERE id_user = ? AND code = ? "
                   + "AND purpose = ? AND is_used = FALSE AND expires_at > NOW() "
                   + "ORDER BY id_otp DESC LIMIT 1";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setString(2, code);
            ps.setString(3, purpose);

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean markUsed(int otpId) {
        String sql = "UPDATE otp_codes SET is_used = TRUE WHERE id_otp = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, otpId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public void invalidateAll(int userId, String purpose) {
        String sql = "UPDATE otp_codes SET is_used = TRUE "
                   + "WHERE id_user = ? AND purpose = ? AND is_used = FALSE";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setString(2, purpose);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean validateOtp(int userId, String code, String purpose) {
        OtpCode otp = verify(userId, code, purpose);
        if (otp != null) {
            markUsed(otp.getId());
            return true;
        }
        return false;
    }

    private OtpCode mapRow(ResultSet rs) throws SQLException {
        OtpCode otp = new OtpCode();
        otp.setId(rs.getInt("id_otp"));
        otp.setUserId(rs.getInt("id_user"));
        otp.setCode(rs.getString("code"));
        otp.setPurpose(rs.getString("purpose"));
        Timestamp ts = rs.getTimestamp("expires_at");
        if (ts != null) otp.setExpiresAt(ts.toLocalDateTime());
        otp.setUsed(rs.getBoolean("is_used"));
        return otp;
    }
}
