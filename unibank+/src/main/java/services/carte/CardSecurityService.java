package services.carte;

import utils.HashUtil;
import utils.MyDatabase;

import java.sql.*;

/**
 * Service for managing card security (PIN verification, CVV, failed attempts).
 */
public class CardSecurityService {

    private Connection getConnection() {
        return MyDatabase.getInstance().getConnection();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // VERIFY PIN
    // ──────────────────────────────────────────────────────────────────────────
    public boolean verifyPin(int carteId, String inputPin) {
        String sql = "SELECT pin_code FROM card_security WHERE carte_id=?";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setInt(1, carteId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String stored = rs.getString("pin_code");
                String hashed = HashUtil.hashPin(inputPin);
                return stored.equals(hashed);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // CREATE (called when a card is created for the first time)
    // ──────────────────────────────────────────────────────────────────────────
    public void createSecurity(int carteId, String pin, String cvv) {
        String sql = "INSERT INTO card_security (carte_id, pin_code, cvv, failed_attempts, is_locked) " +
                     "VALUES (?, ?, ?, 0, 0)";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setInt(1, carteId);
            ps.setString(2, HashUtil.hashPin(pin));
            ps.setString(3, cvv);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // INCREMENT failed attempts
    // ──────────────────────────────────────────────────────────────────────────
    public void incrementAttempts(int carteId) {
        String sql = "UPDATE card_security SET failed_attempts = failed_attempts + 1 WHERE carte_id=?";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setInt(1, carteId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // RESET failed attempts
    // ──────────────────────────────────────────────────────────────────────────
    public void resetAttempts(int carteId) {
        String sql = "UPDATE card_security SET failed_attempts = 0 WHERE carte_id=?";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setInt(1, carteId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
